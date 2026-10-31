package com.workledger.app.ui

/**
 * 底栏选中胶囊的纯计算部分，不依赖 Compose，方便单测。
 * 本版本先用它承载点击位移，后续版本的跟手拖动复用同一套阈值与阻尼。
 */
internal object BottomBarMetrics {
    const val EDGE_DAMP_RATIO = 0.25f
    const val DEFAULT_EDGE_DAMPING = 4f
    const val PRESS_SCALE = 0.97f
    const val SWITCH_VELOCITY_DP_PER_SECOND = 700f

    /** 单个页签宽度。行宽未知时返回 0，避免首帧画出半格胶囊。 */
    fun cellWidth(rowWidthPx: Float, tabCount: Int): Float {
        if (rowWidthPx <= 0f || tabCount <= 0) return 0f
        return rowWidthPx / tabCount
    }

    /**
     * 选中胶囊的水平位移。索引越界会收敛到首尾；
     * 拖动产生的额外位移在两端按 [EDGE_DAMP_RATIO] 阻尼，最大不超过 [edgeDampingPx]。
     */
    fun capsuleOffset(
        index: Int,
        tabCount: Int,
        cellWidthPx: Float,
        dragOffsetPx: Float = 0f,
        edgeDampingPx: Float = DEFAULT_EDGE_DAMPING,
    ): Float {
        if (tabCount <= 0 || cellWidthPx <= 0f) return 0f
        val clampedIndex = index.coerceIn(0, tabCount - 1)
        val maxOffset = (tabCount - 1) * cellWidthPx
        val target = clampedIndex * cellWidthPx + dragOffsetPx
        return when {
            target < 0f -> target.coerceAtLeast(-edgeDampingPx) * EDGE_DAMP_RATIO
            target > maxOffset ->
                maxOffset + (target - maxOffset).coerceAtMost(edgeDampingPx) * EDGE_DAMP_RATIO

            else -> target
        }
    }

    /** 拖动结束或实时预览时的目标页签：越过半格才算切换。 */
    fun targetIndex(
        offsetPx: Float,
        cellWidthPx: Float,
        tabCount: Int,
        currentIndex: Int,
    ): Int {
        if (cellWidthPx <= 0f || tabCount <= 0) return currentIndex
        val units = offsetPx / cellWidthPx
        val candidate = if (units >= 0f) {
            Math.floor(units + 0.5).toInt()
        } else {
            Math.ceil(units - 0.5).toInt()
        }
        return candidate.coerceIn(0, tabCount - 1)
    }

    /**
     * 松手后的目标页签：速度足够快时按方向切换，否则看是否越过半格。
     * 快速反向拖动不会被旧的累计位移误导。
     */
    fun settleTarget(
        currentIndex: Int,
        dragOffsetPx: Float,
        cellWidthPx: Float,
        velocityPxPerSecond: Float,
        velocityThresholdPxPerSecond: Float,
        tabCount: Int = 3,
    ): Int {
        if (cellWidthPx <= 0f || tabCount <= 0 || currentIndex !in 0 until tabCount) {
            return currentIndex
        }
        return when {
            velocityPxPerSecond <= -velocityThresholdPxPerSecond ->
                (currentIndex - 1).coerceAtLeast(0)

            velocityPxPerSecond >= velocityThresholdPxPerSecond ->
                (currentIndex + 1).coerceAtMost(tabCount - 1)

            else -> targetIndex(
                offsetPx = currentIndex * cellWidthPx + dragOffsetPx,
                cellWidthPx = cellWidthPx,
                tabCount = tabCount,
                currentIndex = currentIndex,
            )
        }
    }

    /** 当前拖动位置最多允许越过首尾 [DEFAULT_EDGE_DAMPING] 像素。 */
    fun clampDragOffset(
        dragOffsetPx: Float,
        currentIndex: Int,
        tabCount: Int,
        cellWidthPx: Float,
    ): Float {
        if (cellWidthPx <= 0f || tabCount <= 0) return 0f
        val min = -currentIndex * cellWidthPx - DEFAULT_EDGE_DAMPING
        val max = (tabCount - 1 - currentIndex) * cellWidthPx + DEFAULT_EDGE_DAMPING
        return dragOffsetPx.coerceIn(min, max)
    }
}
