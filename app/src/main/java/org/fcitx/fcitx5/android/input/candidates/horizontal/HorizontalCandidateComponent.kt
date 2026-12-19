/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.candidates.horizontal

import android.util.DisplayMetrics
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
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
import org.fcitx.fcitx5.android.input.keyboard.CommonKeyActionListener
import org.mechdancer.dependency.manager.must
import splitties.dimensions.dp
import kotlin.math.abs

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

    private var isUserDragging = false
    private var dragAccumulatedDx = 0
    private var dragStartFirstComplete = 0
    private var dragStartLastComplete = 0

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
                    val idx = holder.idx
                    val text = holder.candidate.text
                    fcitx.launchOnReady {
                        CommonKeyActionListener.onCandidateSelected(it, idx, text)
                    }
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

    private fun smoothPageScrollTo(targetPos: Int, snapPreference: Int) {
        val clamped = targetPos.coerceIn(0, (adapter.itemCount - 1).coerceAtLeast(0))
        val scroller = object : LinearSmoothScroller(context) {
            override fun getHorizontalSnapPreference(): Int = snapPreference
            override fun calculateSpeedPerPixel(displayMetrics: DisplayMetrics): Float {
                return 65f / displayMetrics.densityDpi
            }
        }.apply {
            targetPosition = clamped
        }
        layoutManager.startSmoothScroll(scroller)
    }

    private fun flipPage(direction: Int) {
        val count = adapter.itemCount
        if (count <= 0) return
        if (direction > 0) {
            val target = (dragStartLastComplete + 1).coerceAtMost(count - 1)
            if (!isLoadingMore && !reachedEnd && target >= count - 12) {
                loadMoreCandidates(generation, count)
            }
            smoothPageScrollTo(target, LinearSmoothScroller.SNAP_TO_START)
        } else {
            val target = (dragStartFirstComplete - 1).coerceAtLeast(0)
            val snap = if (target == 0) {
                LinearSmoothScroller.SNAP_TO_START
            } else {
                LinearSmoothScroller.SNAP_TO_END
            }
            smoothPageScrollTo(target, snap)
        }
    }

    override val view by lazy {
        RecyclerView(context).apply {
            id = R.id.candidate_view
            itemAnimator = null
            isHorizontalFadingEdgeEnabled = true
            setFadingEdgeLength(context.dp(16))
            overScrollMode = RecyclerView.OVER_SCROLL_IF_CONTENT_SCROLLS
            adapter = this@HorizontalCandidateComponent.adapter
            layoutManager = this@HorizontalCandidateComponent.layoutManager

            onFlingListener = object : RecyclerView.OnFlingListener() {
                override fun onFling(velocityX: Int, velocityY: Int): Boolean {
                    if (abs(velocityX) >= minFlingVelocity) {
                        flipPage(if (velocityX > 0) 1 else -1)
                    }
                    isUserDragging = false
                    dragAccumulatedDx = 0
                    return true
                }
            }

            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    when (newState) {
                        RecyclerView.SCROLL_STATE_DRAGGING -> {
                            if (!isUserDragging) {
                                isUserDragging = true
                                dragAccumulatedDx = 0
                                val firstComp = this@HorizontalCandidateComponent.layoutManager
                                    .findFirstCompletelyVisibleItemPosition()
                                dragStartFirstComplete = if (firstComp >= 0) firstComp
                                else this@HorizontalCandidateComponent.layoutManager
                                    .findFirstVisibleItemPosition().coerceAtLeast(0)

                                val lastComp = this@HorizontalCandidateComponent.layoutManager
                                    .findLastCompletelyVisibleItemPosition()
                                dragStartLastComplete = if (lastComp >= 0) lastComp
                                else this@HorizontalCandidateComponent.layoutManager
                                    .findLastVisibleItemPosition().coerceAtLeast(0)
                            }
                        }
                        RecyclerView.SCROLL_STATE_IDLE -> {
                            if (isUserDragging) {
                                val threshold = (recyclerView.width * 0.14f).toInt().coerceAtLeast(1)
                                if (abs(dragAccumulatedDx) >= threshold) {
                                    flipPage(if (dragAccumulatedDx > 0) 1 else -1)
                                }
                                isUserDragging = false
                                dragAccumulatedDx = 0
                            }
                        }
                    }
                }

                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (isUserDragging) {
                        dragAccumulatedDx += dx
                    }
                    if (dx > 0 && !isLoadingMore && !reachedEnd) {
                        val lastVisible =
                            this@HorizontalCandidateComponent.layoutManager.findLastVisibleItemPosition()
                        val loaded = this@HorizontalCandidateComponent.adapter.itemCount
                        if (loaded > 0 && lastVisible >= loaded - 8) {
                            loadMoreCandidates(generation, loaded)
                        }
                    }
                }
            })
        }
    }

    override fun onPreeditEmptyStateUpdate(empty: Boolean) {
        val shouldHighlight = !empty
        if (adapter.highlightFirst != shouldHighlight) {
            adapter.highlightFirst = shouldHighlight
            if (adapter.itemCount > 0) {
                adapter.notifyItemChanged(0)
            }
        }
    }

    override fun onCandidateUpdate(data: FcitxEvent.CandidateListEvent.Data) {
        generation += 1
        isLoadingMore = false
        hasReportedInitialOffset = false
        isUserDragging = false
        dragAccumulatedDx = 0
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
