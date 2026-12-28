package dev.dancingroot.gravity

import android.appwidget.AppWidgetHostView
import android.content.res.ColorStateList
import android.graphics.RectF
import android.util.Log
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class PhysicsEngine(private val root: ViewGroup, private val workspaceId: Int) {
	private class Body(val view: View, val x: Float, val y: Float, val box: RectF) {
		val baseX = view.translationX
		val baseY = view.translationY
		val baseRotation = view.rotation
		var dx = 0f
		var dy = 0f
		var vx = 0f
		var vy = 0f
		val left get() = x + box.left + dx
		val top get() = y + box.top + dy
	}

	private val bodies = LinkedHashMap<View, Body>()
	private val labels = HashMap<TextView, ColorStateList>()
	private val unclipped = HashMap<ViewGroup, Boolean>()
	private val dockVisibility = HashMap<View, Int>()
	private var lastLoggedBodyCount = -1
	private var gx = 0f
	private var gy = 0f
	private var last = 0L
	private var running = false

	private val frame = object : Choreographer.FrameCallback {
		override fun doFrame(now: Long) {
			if (!running) return
			val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, 0.033f)
			last = now
			sync()
			step(dt)
			Choreographer.getInstance().postFrameCallback(this)
		}
	}

	fun setGravity(x: Float, y: Float) {
		if (x.isFinite() && y.isFinite()) {
			gx = x.coerceIn(-1.5f, 1.5f)
			gy = y.coerceIn(-1.5f, 1.5f)
		}
	}

	fun start() {
		if (running) return
		running = true
		last = 0L
		hideDockApps()
		bodies.values.forEach { it.view.animate().cancel() }
		Log.i(GravityContract.TAG, "Physics started; workspace=$workspaceId root=${root.width}x${root.height}")
		Choreographer.getInstance().postFrameCallback(frame)
	}

	fun pause() {
		running = false
		Choreographer.getInstance().removeFrameCallback(frame)
		last = 0L
		gx = 0f
		gy = 0f
		bodies.values.forEach {
			it.vx = 0f
			it.vy = 0f
		}
	}

	fun restore() {
		pause()
		bodies.values.forEach { reset(it) }
		bodies.clear()
		labels.forEach { (view, colors) -> view.setTextColor(colors) }
		labels.clear()
		unclipped.forEach { (view, clip) -> view.clipChildren = clip }
		unclipped.clear()
		dockVisibility.forEach { (view, visibility) -> view.visibility = visibility }
		dockVisibility.clear()
	}

	private fun reset(b: Body) {
		b.view.animate().cancel()
		b.view.translationX = b.baseX
		b.view.translationY = b.baseY
		b.view.rotation = b.baseRotation
	}

	private fun items(): List<View> {
		val workspace = root.findViewById<ViewGroup>(workspaceId) ?: return emptyList()
		val origin = IntArray(2).also { root.getLocationOnScreen(it) }
		val at = IntArray(2)
		for (i in 0 until workspace.childCount) {
			val page = workspace.getChildAt(i) as? ViewGroup ?: continue
			page.getLocationOnScreen(at)
			if (!page.isShown || abs(at[0] - origin[0]) > root.width * 0.02f) continue
			val found = ArrayList<View>()
			collectItems(page, found)
			Log.i(GravityContract.TAG, "Workspace page ${page.javaClass.name}: ${found.size} physics items")
			return found
		}
		Log.w(GravityContract.TAG, "No settled workspace page found among ${workspace.childCount} pages")
		return emptyList()
	}

	private fun collectItems(group: ViewGroup, out: MutableList<View>) {
		for (index in 0 until group.childCount) {
			val child = group.getChildAt(index)
			if (!child.isShown || child.width <= 0 || child.height <= 0) continue
			if (child is AppWidgetHostView || isWorkspaceItem(child)) {
				out.add(child)
			} else if (child is ViewGroup) {
				collectItems(child, out)
			}
		}
	}

	private fun isWorkspaceItem(view: View): Boolean {
		if (view is AppWidgetHostView || view is ImageView || view is TextView && view.isClickable) return true
		if (view !is ViewGroup || view.childCount == 0 || view.childCount > 12) return false
		var visualChildren = 0
		for (index in 0 until view.childCount) {
			val child = view.getChildAt(index)
			if (child is ImageView || child is TextView || child is AppWidgetHostView) visualChildren++
		}
		return visualChildren > 0 && (view.isClickable || view.isFocusable || view.contentDescription != null || view.childCount <= 4)
	}

	private fun hideDockApps() {
		val dockId = root.resources.getIdentifier("hotseat", "id", root.context.packageName)
		val dock = if (dockId != 0) root.findViewById<ViewGroup>(dockId) else null
		if (dock == null) {
			Log.w(GravityContract.TAG, "Dock view not found; app icons were not hidden")
			return
		}
		val apps = ArrayList<View>()
		collectDockApps(dock, apps)
		apps.forEach { view ->
			if (!dockVisibility.containsKey(view)) dockVisibility[view] = view.visibility
			view.visibility = View.GONE
		}
		Log.i(GravityContract.TAG, "Hid ${apps.size} dock app views")
	}

	private fun collectDockApps(group: ViewGroup, out: MutableList<View>) {
		for (index in 0 until group.childCount) {
			val child = group.getChildAt(index)
			if (!child.isShown) continue
			if (child is ViewGroup) {
				collectDockApps(child, out)
			} else if ((child.isClickable || child.isFocusable) && child.contentDescription != null) {
				out.add(child)
			}
		}
	}

	private fun sync() {
		val current = items()
		val iterator = bodies.values.iterator()
		while (iterator.hasNext()) {
			val body = iterator.next()
			if (body.view !in current) { reset(body); iterator.remove() }
		}
		for (view in current) {
			if (view in bodies) continue
			unclip(view)
			hideLabels(view)
			val origin = IntArray(2).also { root.getLocationOnScreen(it) }
			val at = IntArray(2).also { view.getLocationOnScreen(it) }
			bodies[view] = Body(view, at[0] - origin[0] - view.translationX, at[1] - origin[1] - view.translationY, bounds(view))
		}
		if (bodies.size != lastLoggedBodyCount) {
			lastLoggedBodyCount = bodies.size
			Log.i(GravityContract.TAG, "Active physics bodies: $lastLoggedBodyCount")
		}
	}

	private fun bounds(view: View): RectF {
		val full = RectF(0f, 0f, view.width.toFloat(), view.height.toFloat())
		val union = RectF()
		if (view is ViewGroup) for (i in 0 until view.childCount) {
			val c = view.getChildAt(i)
			if (c.isShown && (c is ImageView || c is ViewGroup))
				union.union(c.left.toFloat(), c.top.toFloat(), c.right.toFloat(), c.bottom.toFloat())
		}
		if (!union.isEmpty) return union
		full.inset(view.width * 0.14f, view.height * 0.14f)
		return full
	}

	private fun unclip(view: View) {
		if (view is ViewGroup) {
			if (view !in unclipped) unclipped[view] = view.clipChildren
			view.clipChildren = false
		}
		var parent = view.parent as? ViewGroup
		while (parent != null) {
			if (parent !in unclipped) unclipped[parent] = parent.clipChildren
			parent.clipChildren = false
			if (parent === root) break
			parent = parent.parent as? ViewGroup
		}
	}

	// Transparent text keeps icons that draw their own label visible.
	private fun hideLabels(view: View) {
		if (view is AppWidgetHostView) return
		if (view is TextView) {
			if (view !in labels) labels[view] = view.textColors
			view.setTextColor(0)
		} else if (view is ViewGroup) {
			for (i in 0 until view.childCount) hideLabels(view.getChildAt(i))
		}
	}

	private fun step(dt: Float) {
		val damping = (1f - 1.5f * dt).coerceIn(0f, 1f)
		for (b in bodies.values) {
			b.vx = (b.vx + gx * 4000f * dt) * damping
			b.vy = (b.vy + gy * 4000f * dt) * damping
			b.dx += b.vx * dt
			b.dy += b.vy * dt
		}
		val list = bodies.values.toList()
		repeat(4) {
			for (i in list.indices) for (j in i + 1 until list.size) collide(list[i], list[j])
			list.forEach { constrain(it) }
		}
		for (b in list) {
			b.view.translationX = b.baseX + b.dx
			b.view.translationY = b.baseY + b.dy
			b.view.rotation = b.baseRotation + (b.vx * 0.01f).coerceIn(-8f, 8f)
		}
	}

	private fun collide(a: Body, b: Body) {
		val ox = min(a.left + a.box.width(), b.left + b.box.width()) - max(a.left, b.left)
		val oy = min(a.top + a.box.height(), b.top + b.box.height()) - max(a.top, b.top)
		if (ox <= 0f || oy <= 0f) return
		if (ox < oy) {
			val s = if (a.left < b.left) -1f else 1f
			a.dx += s * ox / 2; b.dx -= s * ox / 2
			if ((a.vx - b.vx) * s < 0f) { val v = (a.vx + b.vx) / 2; a.vx = v; b.vx = v }
		} else {
			val s = if (a.top < b.top) -1f else 1f
			a.dy += s * oy / 2; b.dy -= s * oy / 2
			if ((a.vy - b.vy) * s < 0f) { val v = (a.vy + b.vy) / 2; a.vy = v; b.vy = v }
		}
	}

	@Suppress("DEPRECATION")
	private fun constrain(b: Body) {
		val insets = root.rootWindowInsets
		val minX = -b.x - b.box.left
		val maxX = max(minX, root.width - b.box.width() - b.x - b.box.left)
		val minY = (insets?.systemWindowInsetTop ?: 0) - b.y - b.box.top
		val maxY = max(minY, root.height - (insets?.systemWindowInsetBottom ?: 0) - b.box.height() - b.y - b.box.top)
		if (b.dx < minX || b.dx > maxX) { b.dx = b.dx.coerceIn(minX, maxX); b.vx = 0f }
		if (b.dy < minY || b.dy > maxY) { b.dy = b.dy.coerceIn(minY, maxY); b.vy = 0f }
	}
}
