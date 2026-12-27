# 糯糯（NuoNuo）- 通用视频解析桥接（yt-dlp）
# 基于 link-downloader 的 yt-dlp 使用方式，通过 Chaquopy 在应用内运行。
# SPDX-License-Identifier: AGPL-3.0-or-later

import json


def _headers(info):
    headers = info.get('http_headers') or {}
    # 只保留下载需要的请求头，避免把大对象或私有字段带过去
    keep = {}
    for key, value in headers.items():
        if not isinstance(value, str):
            continue
        low = key.lower()
        if low in ('user-agent', 'referer', 'origin', 'accept', 'accept-language',
                   'cookie', 'x-forwarded-for', 'sec-fetch-site', 'sec-fetch-mode',
                   'sec-fetch-dest', 'range'):
            keep[key] = value
    return keep


def _format_item(fmt):
    url = fmt.get('url') or ''
    if not url:
        return None
    protocol = (fmt.get('protocol') or '').lower()
    if protocol and not (protocol.startswith('http') or protocol.startswith('m3u8')):
        return None
    vcodec = fmt.get('vcodec')
    acodec = fmt.get('acodec')
    has_video = vcodec not in (None, '', 'none')
    has_audio = acodec not in (None, '', 'none')
    if not has_video and not has_audio:
        return None
    size = fmt.get('filesize') or fmt.get('filesize_approx') or 0
    try:
        size = int(size)
    except Exception:
        size = 0
    height = fmt.get('height')
    try:
        height = int(height) if height is not None else 0
    except Exception:
        height = 0
    width = fmt.get('width')
    try:
        width = int(width) if width is not None else 0
    except Exception:
        width = 0
    fps = fmt.get('fps')
    try:
        fps = float(fps) if fps is not None else 0
    except Exception:
        fps = 0
    return {
        'url': url,
        'ext': fmt.get('ext') or '',
        'height': height,
        'width': width,
        'fps': fps,
        'filesize': size,
        'formatNote': fmt.get('format_note') or '',
        'formatId': fmt.get('format_id') or '',
        'hasVideo': has_video,
        'hasAudio': has_audio,
        'protocol': protocol,
        'httpHeaders': _headers(fmt),
    }


def _entry_item(entry):
    if not isinstance(entry, dict):
        return None
    url = entry.get('webpage_url') or ''
    if not url:
        raw = entry.get('url') or ''
        if raw.startswith('http'):
            url = raw
        elif raw and (entry.get('ie_key') == 'Youtube' or entry.get('extractor_key') == 'Youtube'):
            url = 'https://www.youtube.com/watch?v=' + raw
        else:
            url = raw
    if not url:
        return None
    return {
        'title': entry.get('title') or '',
        'url': url,
        'uploader': entry.get('uploader') or entry.get('channel') or '',
        'duration': int(entry.get('duration') or 0) if entry.get('duration') else 0,
    }


def _shape(info):
    if info.get('_type') in ('playlist', 'multi_video') or (info.get('entries') and not info.get('formats')):
        entries = []
        for entry in (info.get('entries') or []):
            if len(entries) >= 40:
                break
            item = _entry_item(entry)
            if item:
                entries.append(item)
        return {
            'ok': True,
            'kind': 'playlist',
            'title': info.get('title') or '',
            'site': info.get('extractor_key') or info.get('extractor') or '',
            'uploader': info.get('uploader') or info.get('channel') or '',
            'entries': entries,
            'formats': [],
        }

    formats = []
    seen = set()
    for fmt in (info.get('formats') or []):
        item = _format_item(fmt)
        if not item:
            continue
        # 同一 URL 去重
        key = (item['url'], item['ext'], item['height'])
        if key in seen:
            continue
        seen.add(key)
        formats.append(item)

    # 有些站点只给一个顶层 url，没有 formats 列表
    if not formats and info.get('url'):
        top = {
            'url': info.get('url'),
            'ext': info.get('ext') or 'mp4',
            'vcodec': info.get('vcodec') or 'unknown',
            'acodec': info.get('acodec') or 'unknown',
            'height': info.get('height'),
            'width': info.get('width'),
            'fps': info.get('fps'),
            'filesize': info.get('filesize') or info.get('filesize_approx'),
            'format_note': info.get('format_note') or '',
            'format_id': info.get('format_id') or '',
            'protocol': info.get('protocol') or 'https',
            'http_headers': info.get('http_headers') or {},
        }
        item = _format_item(top)
        if item:
            formats.append(item)

    return {
        'ok': True,
        'kind': 'video',
        'title': info.get('title') or '',
        'site': info.get('extractor_key') or info.get('extractor') or '',
        'uploader': info.get('uploader') or info.get('channel') or info.get('creator') or '',
        'duration': int(info.get('duration') or 0) if info.get('duration') else 0,
        'thumbnail': info.get('thumbnail') or '',
        'webpageUrl': info.get('webpage_url') or '',
        'formats': formats,
        'entries': [],
    }


def extract(url, cookie=''):
    """解析单个链接，返回 JSON 字符串。cookie 可为空。"""
    try:
        import yt_dlp
    except Exception as exc:  # noqa: BLE001
        return json.dumps({'ok': False, 'error': 'yt-dlp 未安装：%s' % exc}, ensure_ascii=False)

    options = {
        'quiet': True,
        'no_warnings': True,
        'skip_download': True,
        'noplaylist': False,
        'extract_flat': 'in_playlist',
        'socket_timeout': 25,
        'retries': 1,
        'nocheckcertificate': True,
        'no_color': True,
        'cachedir': False,
        'geo_bypass': True,
    }
    cookie = (cookie or '').strip()
    if cookie:
        options['http_headers'] = {'Cookie': cookie}
    try:
        with yt_dlp.YoutubeDL(options) as ydl:
            info = ydl.extract_info(url, download=False)
            info = ydl.sanitize_info(info)
        if not isinstance(info, dict):
            return json.dumps({'ok': False, 'error': '解析结果为空'}, ensure_ascii=False)
        return json.dumps(_shape(info), ensure_ascii=False)
    except Exception as exc:  # noqa: BLE001
        message = str(exc).strip() or exc.__class__.__name__
        if message.startswith('ERROR: '):
            message = message[7:]
        return json.dumps({'ok': False, 'error': message[:500]}, ensure_ascii=False)
