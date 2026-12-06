package com.lockin.nobrainrot.service

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import com.lockin.nobrainrot.detector.AccessibilityNodeSnapshot
import com.lockin.nobrainrot.detector.RectBounds

/**
 * Maps an [AccessibilityNodeInfo] hierarchy using breadth-first traversal (BFS)
 * so top-level containers, player overlays, and bottom navigation bars are always
 * captured even in deep Litho/Compose hierarchies (YouTube, Instagram, Facebook).
 */
object AccessibilityNodeMapper {

    private const val MAX_DEPTH = 32
    private const val MAX_NODES = 650

    private class MutableNode(
        val viewIdResourceName: String?,
        val className: String?,
        val text: String?,
        val contentDescription: String?,
        val boundsInScreen: RectBounds,
        val isSelected: Boolean,
        val isChecked: Boolean,
        val isVisibleToUser: Boolean,
        val isPassword: Boolean
    ) {
        val children = mutableListOf<MutableNode>()

        fun freeze(): AccessibilityNodeSnapshot = AccessibilityNodeSnapshot(
            viewIdResourceName = viewIdResourceName,
            className = className,
            text = text,
            contentDescription = contentDescription,
            boundsInScreen = boundsInScreen,
            isSelected = isSelected,
            isChecked = isChecked,
            isVisibleToUser = isVisibleToUser,
            isPassword = isPassword,
            children = children.map { it.freeze() }
        )
    }

    private data class QueueEntry(
        val node: AccessibilityNodeInfo,
        val depth: Int,
        val parentMutable: MutableNode?,
        val shouldRecycle: Boolean
    )

    fun toSnapshot(root: AccessibilityNodeInfo?): AccessibilityNodeSnapshot? {
        if (root == null) return null

        val queue = ArrayDeque<QueueEntry>()
        queue.add(QueueEntry(root, depth = 0, parentMutable = null, shouldRecycle = false))

        var rootMutable: MutableNode? = null
        var count = 0

        while (queue.isNotEmpty() && count < MAX_NODES) {
            val entry = queue.removeFirst()
            val node = entry.node
            try {
                if (entry.depth > MAX_DEPTH) continue
                count++

                val rect = Rect()
                node.getBoundsInScreen(rect)
                val isPassword = node.isPassword

                // Privacy rule: never read text or contentDescription from password fields.
                val safeText = if (isPassword) null else node.text?.toString()
                val safeDesc = if (isPassword) null else node.contentDescription?.toString()

                val mutable = MutableNode(
                    viewIdResourceName = node.viewIdResourceName,
                    className = node.className?.toString(),
                    text = safeText,
                    contentDescription = safeDesc,
                    boundsInScreen = RectBounds(rect.left, rect.top, rect.right, rect.bottom),
                    isSelected = node.isSelected,
                    isChecked = node.isChecked,
                    isVisibleToUser = node.isVisibleToUser,
                    isPassword = isPassword
                )

                if (rootMutable == null) {
                    rootMutable = mutable
                } else {
                    entry.parentMutable?.children?.add(mutable)
                }

                if (entry.depth < MAX_DEPTH && count < MAX_NODES && !isPassword) {
                    val childCount = node.childCount
                    for (i in 0 until childCount) {
                        val child = node.getChild(i) ?: continue
                        queue.addLast(
                            QueueEntry(
                                node = child,
                                depth = entry.depth + 1,
                                parentMutable = mutable,
                                shouldRecycle = true
                            )
                        )
                    }
                }
            } finally {
                if (entry.shouldRecycle) {
                    recycleCompat(node)
                }
            }
        }

        // Recycle any remaining queued children if MAX_NODES was hit.
        while (queue.isNotEmpty()) {
            val remaining = queue.removeFirst()
            if (remaining.shouldRecycle) {
                recycleCompat(remaining.node)
            }
        }

        return rootMutable?.freeze()
    }

    @Suppress("DEPRECATION")
    fun recycleCompat(node: AccessibilityNodeInfo?) {
        if (node != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching { node.recycle() }
        }
    }
}
