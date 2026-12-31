# 糯糯（NuoNuo）- 通用视频解析桥接（yt-dlp）
# 基于 link-downloader 的 yt-dlp 使用方式，通过 Chaquopy 在应用内运行。
# SPDX-License-Identifier: AGPL-3.0-or-later

import importlib
import json
import os
import re
import sys

_ACTIVE_CORE_DIR = ''


def _purge_ytdlp_modules():
    for name in list(sys.modules.keys()):
        if name == 'yt_dlp' or name.startswith('yt_dlp.'):
            sys.modules.pop(name, None)


def configure_core(core_dir=''):
    """切换 yt-dlp 加载路径（幂等，只有目录变化时才卸载重载模块）。"""
    global _ACTIVE_CORE_DIR
    core_dir = (core_dir or '').strip()
    if core_dir and not os.path.isdir(os.path.join(core_dir, 'yt_dlp')):
        core_dir = ''
    if core_dir == _ACTIVE_CORE_DIR:
        return True
    old = _ACTIVE_CORE_DIR
    _purge_ytdlp_modules()
    if old and old in sys.path:
        try:
            sys.path.remove(old)
        except ValueError:
            pass
    if core_dir:
        sys.path.insert(0, core_dir)
    _ACTIVE_CORE_DIR = core_dir
    try:
        importlib.invalidate_caches()
        import yt_dlp  # noqa: F401
        return True
    except Exception:
        if core_dir and core_dir in sys.path:
            sys.path.remove(core_dir)
        _ACTIVE_CORE_DIR = ''
        _purge_ytdlp_modules()
        return False


def reset_to_bundled():
    return configure_core('')


def kernel_version(core_dir=''):
    """返回 "版本号|1或0"（1 表示在线内核，0 表示内置）。"""
    ok = configure_core(core_dir)
    try:
        from yt_dlp import version as v
        ver = getattr(v, '__version__', '') or ''
        return '%s|%d' % (ver, 1 if (ok and _ACTIVE_CORE_DIR) else 0)
    except Exception:
        return 'unknown|0'


def _headers(info):
    headers = info.get('http_headers') or {}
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
    vcodec_s = (vcodec or '').lower()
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
        'vcodec': vcodec_s[:24],
        'httpHeaders': _headers(fmt),
    }


def _subtitles(info):
    manual = info.get('subtitles') or {}
    auto = info.get('automatic_captions') or {}
    out = []
    langs = list(manual.keys()) + [k for k in auto.keys() if k not in manual]

    def rank(lang):
        low = lang.lower()
        if low.startswith('zh'):
            return (0, 0 if 'hans' in low or low in ('zh-cn', 'zh') else 1, lang)
        if low.startswith('en'):
            return (1, 0, lang)
        return (2, 0, lang)

    langs.sort(key=rank)
    for lang in langs[:25]:
        entries = manual.get(lang) or auto.get(lang) or []
        chosen = None
        for ext in ('srt', 'vtt'):
            for e in entries:
                if e.get('ext') == ext and e.get('url'):
                    chosen = e
                    break
            if chosen:
                break
        if not chosen:
            continue
        label = '%s%s' % (lang, '（自动）' if lang not in manual else '')
        out.append({
            'lang': lang,
            'label': label,
            'url': chosen.get('url'),
            'ext': chosen.get('ext') or 'vtt',
            'auto': lang not in manual,
        })
    return out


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
            if len(entries) >= 100:
                break
            item = _entry_item(entry)
            if item:
                entries.append(item)
        return {
            'ok': True,
            'kind': 'playlist',
            'title': info.get('title') or '',
            'description': (info.get('description') or '')[:6000],
            'site': info.get('extractor_key') or info.get('extractor') or '',
            'uploader': info.get('uploader') or info.get('channel') or '',
            'entries': entries,
            'formats': [],
            'subtitles': [],
            'tags': [],
        }

    formats = []
    seen = set()
    for fmt in (info.get('formats') or []):
        item = _format_item(fmt)
        if not item:
            continue
        key = (item['url'], item['ext'], item['height'])
        if key in seen:
            continue
        seen.add(key)
        formats.append(item)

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

    tags = [str(t) for t in (info.get('tags') or []) if isinstance(t, str) and t.strip()][:30]

    return {
        'ok': True,
        'kind': 'video',
        'title': info.get('title') or '',
        'description': (info.get('description') or '')[:6000],
        'tags': tags,
        'subtitles': _subtitles(info),
        'site': info.get('extractor_key') or info.get('extractor') or '',
        'uploader': info.get('uploader') or info.get('channel') or info.get('creator') or '',
        'duration': int(info.get('duration') or 0) if info.get('duration') else 0,
        'thumbnail': info.get('thumbnail') or '',
        'webpageUrl': info.get('webpage_url') or '',
        'formats': formats,
        'entries': [],
    }


def _first_url(node):
    if not node:
        return ''
    if isinstance(node, str):
        return node if node.startswith('http') else ''
    if isinstance(node, dict):
        for key in ('url_list', 'urlList', 'urls'):
            arr = node.get(key)
            if isinstance(arr, list):
                for item in arr:
                    if isinstance(item, str) and item.startswith('http'):
                        return item
        for key in ('url', 'src', 'playUrl', 'play_url'):
            value = node.get(key)
            if isinstance(value, str) and value.startswith('http'):
                return value
    return ''


def _tiktok_photo(url, ydl, info):
    """TikTok 图片帖：yt-dlp 只把音乐当音频格式返回，这里额外取图片清单与作品原声。"""
    if 'tiktok.com' not in (url or '').lower():
        return None
    try:
        video_id = str((info or {}).get('id') or '')
        if not video_id:
            match = re.search(r'/(?:video|photo)/(\d+)', url)
            if match:
                video_id = match.group(1)
        if not video_id:
            return None
        webpage_url = (info or {}).get('webpage_url') or ''
        if '/video/' not in webpage_url and '/photo/' not in webpage_url:
            webpage_url = 'https://www.tiktok.com/@_/video/%s' % video_id
        try:
            from yt_dlp.extractor.tiktok import TikTokIE
            ie = ydl.get_info_extractor('TikTok') if hasattr(ydl, 'get_info_extractor') else None
            if ie is None:
                ie = TikTokIE(ydl)
        except Exception:
            return None
        data, status = ie._extract_web_data_and_status(webpage_url, video_id, fatal=False)
        if not data:
            return None
        post = data.get('image_post_info') or data.get('imagePostInfo') or {}
        raw_images = post.get('images') or post.get('imageList') or data.get('images') or []
        images = []
        for item in raw_images:
            if isinstance(item, str):
                u = item
            else:
                u = (_first_url(item.get('display_image'))
                     or _first_url(item.get('displayImage'))
                     or _first_url(item.get('owner_watermark_image'))
                     or _first_url(item.get('ownerWatermarkImage'))
                     or _first_url(item.get('thumbnail'))
                     or _first_url(item.get('image_url')))
            if u and u not in images:
                images.append(u)
        if not images:
            return None
        music = data.get('music') or {}
        music_url = ''
        if isinstance(music, dict):
            pu = music.get('playUrl') or music.get('play_url')
            if isinstance(pu, str):
                music_url = pu if pu.startswith('http') else ''
            else:
                music_url = _first_url(pu) or _first_url(music.get('playAddr')) or _first_url(music.get('play_addr'))
        headers = _headers(info or {})
        headers.setdefault('User-Agent', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36')
        headers.setdefault('Referer', 'https://www.tiktok.com/')
        author = data.get('author') or data.get('authorInfo') or {}
        return {
            'images': images,
            'musicUrl': music_url,
            'imageHeaders': headers,
            'musicHeaders': headers,
            'title': data.get('desc') or '',
            'uploader': author.get('nickname') or author.get('uniqueId') or '',
            'webpageUrl': webpage_url,
        }
    except Exception:
        return None


def _looks_like_photo(url, info):
    if '/photo/' in (url or '').lower():
        return True
    if not info:
        return True
    try:
        if int(info.get('duration') or 0) <= 0:
            return True
    except Exception:
        pass
    formats = info.get('formats') or []
    has_video = any(
        (f.get('vcodec') not in (None, '', 'none')) for f in formats if isinstance(f, dict))
    return not has_video


def extract(url, cookie='', cookie_file='', core_dir=''):
    """解析单个链接，返回 JSON 字符串。"""
    configure_core(core_dir)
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
        if cookie.lower().startswith('cookie:'):
            cookie = cookie.split(':', 1)[1].strip()
        options['http_headers'] = {'Cookie': cookie}
    cookie_file = (cookie_file or '').strip()
    if cookie_file and os.path.isfile(cookie_file):
        options['cookiefile'] = cookie_file

    try:
        with yt_dlp.YoutubeDL(options) as ydl:
            info = None
            failure = None
            try:
                info = ydl.extract_info(url, download=False)
                info = ydl.sanitize_info(info)
            except Exception as exc:  # noqa: BLE001
                failure = exc
            photo = None
            if 'tiktok.com' in (url or '').lower() and (info is None or _looks_like_photo(url, info)):
                photo = _tiktok_photo(url, ydl, info or {})
            if info is None and photo is None:
                raise failure or RuntimeError('解析结果为空')
            if not isinstance(info, dict):
                info = {}
            if photo:
                if not info.get('title'):
                    info['title'] = photo.get('title') or ''
                if not info.get('uploader'):
                    info['uploader'] = photo.get('uploader') or ''
                if not info.get('webpageUrl'):
                    info['webpageUrl'] = photo.get('webpageUrl') or url
                if not info.get('site'):
                    info['site'] = 'TikTok'
                shaped = _shape(info)
                shaped['images'] = photo['images']
                shaped['imageHeaders'] = photo['imageHeaders']
                shaped['musicUrl'] = photo['musicUrl']
                shaped['musicHeaders'] = photo['musicHeaders']
                return json.dumps(shaped, ensure_ascii=False)
            return json.dumps(_shape(info), ensure_ascii=False)
    except Exception as exc:  # noqa: BLE001
        message = str(exc).strip() or exc.__class__.__name__
        if message.startswith('ERROR: '):
            message = message[7:]
        return json.dumps({'ok': False, 'error': message[:500]}, ensure_ascii=False)
