/*
 * 网盘分享详情页与转存目录页使用的列表组圆角与弹簧动效规格（取自 YunX Theme.kt 参数）。
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

internal val ListGroupGap = 3.dp
private val ListGroupInnerCorner = 2.dp
private val GroupOuterCorner = 16.dp

internal enum class ListGroupPos { FIRST, MIDDLE, LAST, SINGLE }

internal fun listGroupShape(pos: ListGroupPos): RoundedCornerShape {
    val top = if (pos == ListGroupPos.FIRST || pos == ListGroupPos.SINGLE) GroupOuterCorner else ListGroupInnerCorner
    val bottom = if (pos == ListGroupPos.LAST || pos == ListGroupPos.SINGLE) GroupOuterCorner else ListGroupInnerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

internal fun listGroupShape(index: Int, count: Int): RoundedCornerShape = listGroupShape(
    when {
        count <= 1 -> ListGroupPos.SINGLE
        index <= 0 -> ListGroupPos.FIRST
        index >= count - 1 -> ListGroupPos.LAST
        else -> ListGroupPos.MIDDLE
    }
)

private const val SPATIAL_DAMPING = 0.86f
private const val SPATIAL_STIFFNESS = 380f
private const val EFFECTS_STIFFNESS = 500f

fun <T> spatialDefault(): FiniteAnimationSpec<T> =
    spring(dampingRatio = SPATIAL_DAMPING, stiffness = SPATIAL_STIFFNESS)

fun <T> spatialFast(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 0.9f, stiffness = 600f)

fun <T> effectsDefault(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 1f, stiffness = EFFECTS_STIFFNESS)

fun <T> effectsFast(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 1f, stiffness = 800f)
