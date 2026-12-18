/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.candidates.horizontal

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.daemon.launchOnReady
import org.fcitx.fcitx5.android.input.bar.ExpandButtonStateMachine.BooleanKey.ExpandedCandidatesEmpty
import org.fcitx.fcitx5.android.input.bar.ExpandButtonStateMachine.TransitionEvent.ExpandedCandidatesUpdated
import org.fcitx.fcitx5.android.input.bar.KawaiiBarComponent
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcastReceiver
import org.fcitx.fcitx5.android.input.candidates.CandidateViewHolder
import org.fcitx.fcitx5.android.input.dependency.UniqueViewComponent
import org.fcitx.fcitx5.android.input.dependency.context
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.inputView
import org.fcitx.fcitx5.android.input.dependency.theme
import org.mechdancer.dependency.manager.must
import splitties.dimensions.dp
import kotlin.math.max

class HorizontalCandidateComponent :
    UniqueViewComponent<HorizontalCandidateComponent, RecyclerView>(), InputBroadcastReceiver {

    private val context by manager.context()
    private val fcitx by manager.fcitx()
    private val theme by manager.theme()
    private val inputView by manager.inputView()
    private val bar: KawaiiBarComponent by manager.must()

    private val pageSize = 32
    private var generation = 0L
    private var isLoadingMore = false
    private var reachedEnd = false
    private var hasReportedInitialOffset = false

    // Since expanded candidate window is created once the expand button was clicked,
    // we need to replay the last offset
    private val _expandedCandidateOffset = MutableSharedFlow<Int>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val expandedCandidateOffset = _expandedCandidateOffset.asSharedFlow()

    private fun refreshExpanded(visibleCount: Int) {
        val total = adapter.total
        val emptyExpanded = adapter.itemCount == 0 || (total >= 0 && visibleCount >= total)
        val emitOffset = if (adapter.itemCount == 0) 0 else visibleCount.coerceAtLeast(1)
        _expandedCandidateOffset.tryEmit(emitOffset)
        bar.expandButtonStateMachine.push(
            ExpandedCandidatesUpdated,
            ExpandedCandidatesEmpty to emptyExpanded
        )
    }

    val adapter: HorizontalCandidateViewAdapter by lazy {
        object : HorizontalCandidateViewAdapter(theme) {
            override fun onBindViewHolder(holder: CandidateViewHolder, position: Int) {
                super.onBindViewHolder(holder, position)
                holder.itemView.setOnClickListener {
                    fcitx.launchOnReady { it.select(holder.idx) }
                }
                holder.itemView.setOnLongClickListener {
                    inputView.showCandidateActionMenu(holder.idx, holder.candidate.text, holder.ui.root)
                    true
                }
            }

            override fun onViewRecycled(holder: CandidateViewHolder) {
                holder.itemView.setOnClickListener(null)
                holder.itemView.setOnLongClickListener(null)
                super.onViewRecycled(holder)
            }
        }
    }

    val layoutManager: LinearLayoutManager by lazy {
        object : LinearLayoutManager(context, RecyclerView.HORIZONTAL, false) {
            override fun onLayoutCompleted(state: RecyclerView.State) {
                super.onLayoutCompleted(state)
                if (!hasReportedInitialOffset) {
                    hasReportedInitialOffset = true
                    refreshExpanded(childCount)
                }
            }
        }
    }

    private fun loadMoreCandidates(expectedGeneration: Long, offset: Int) {
        if (isLoadingMore || reachedEnd || expectedGeneration != generation) return
        isLoadingMore = true
        fcitx.launchOnReady { api ->
            val more = api.getCandidates(offset, pageSize)
            view.post {
                if (expectedGeneration != generation) return@post
                isLoadingMore = false
                if (more.isEmpty()) {
                    reachedEnd = true
                } else {
                    adapter.appendCandidates(more)
                    val total = adapter.total
                    reachedEnd = more.size < pageSize || (total in 0..adapter.itemCount)
                }
            }
        }
    }

    private inner class CandidateDividerDecoration : RecyclerView.ItemDecoration() {
        private val widthPx = max(1, context.dp(1))
        private val paint = Paint().apply {
            color = theme.dividerColor
            style = Paint.Style.FILL
        }

        override fun getItemOffsets(
            outRect: Rect,
            view: View,
            parent: RecyclerView,
            state: RecyclerView.State
        ) {
            val pos = parent.getChildAdapterPosition(view)
            val count = parent.adapter?.itemCount ?: 0
            outRect.set(0, 0, if (pos in 0 until count - 1) widthPx else 0, 0)
        }

        override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
            val height = parent.height
            if (height <= 0) return
            val dividerHeight = (height * 0.44f).toInt()
            val top = (height - dividerHeight) / 2f
            val bottom = top + dividerHeight
            val itemCount = parent.adapter?.itemCount ?: 0
            for (i in 0 until parent.childCount) {
                val child = parent.getChildAt(i) ?: continue
                val pos = parent.getChildAdapterPosition(child)
                if (pos < 0 || pos >= itemCount - 1) continue
                val left = child.right.toFloat()
                c.drawRect(left, top, left + widthPx, bottom, paint)
            }
        }
    }

    override val view by lazy {
        RecyclerView(context).apply {
            id = R.id.candidate_view
            itemAnimator = null
            isHorizontalFadingEdgeEnabled = true
            setFadingEdgeLength(context.dp(18))
            overScrollMode = RecyclerView.OVER_SCROLL_IF_CONTENT_SCROLLS
            adapter = this@HorizontalCandidateComponent.adapter
            layoutManager = this@HorizontalCandidateComponent.layoutManager
            addItemDecoration(CandidateDividerDecoration())
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (dx <= 0 || isLoadingMore || reachedEnd) return
                    val lastVisible = this@HorizontalCandidateComponent.layoutManager.findLastVisibleItemPosition()
                    val loaded = this@HorizontalCandidateComponent.adapter.itemCount
                    if (loaded > 0 && lastVisible >= loaded - 6) {
                        loadMoreCandidates(generation, loaded)
                    }
                }
            })
        }
    }

    override fun onCandidateUpdate(data: FcitxEvent.CandidateListEvent.Data) {
        generation += 1
        isLoadingMore = false
        hasReportedInitialOffset = false
        val candidates = data.candidates
        val total = data.total
        reachedEnd = candidates.isEmpty() || (total in 0..candidates.size)
        adapter.updateCandidates(candidates, total)
        layoutManager.scrollToPositionWithOffset(0, 0)
        if (candidates.isEmpty()) {
            hasReportedInitialOffset = true
            refreshExpanded(0)
        } else if (!reachedEnd && candidates.size < pageSize) {
            loadMoreCandidates(generation, candidates.size)
        }
    }
}
