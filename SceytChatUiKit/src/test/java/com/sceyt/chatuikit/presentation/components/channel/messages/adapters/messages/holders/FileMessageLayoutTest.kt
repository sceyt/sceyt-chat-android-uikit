package com.sceyt.chatuikit.presentation.components.channel.messages.adapters.messages.holders

import android.app.Application
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.common.truth.Truth.assertWithMessage
import com.sceyt.chatuikit.R
import com.sceyt.chatuikit.presentation.custom_views.DecoratedTextView
import kotlin.math.abs
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w392dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FileMessageLayoutTest {
    @Test
    fun `incoming file text is centered beside the icon`() {
        assertContentCentered(R.layout.sceyt_item_inc_file_message, showThumbnail = false)
    }

    @Test
    fun `incoming file text is centered beside the thumbnail`() {
        assertContentCentered(R.layout.sceyt_item_inc_file_message, showThumbnail = true)
    }

    @Test
    fun `outgoing file text is centered beside the icon`() {
        assertContentCentered(R.layout.sceyt_item_out_file_message, showThumbnail = false)
    }

    @Test
    fun `outgoing file text is centered beside the thumbnail`() {
        assertContentCentered(R.layout.sceyt_item_out_file_message, showThumbnail = true)
    }

    @Test
    fun `incoming large file text keeps its spacing`() {
        for (scale in listOf(1.5f, 2f)) {
            for (showThumbnail in listOf(false, true)) {
                assertContentCentered(R.layout.sceyt_item_inc_file_message, showThumbnail, scale)
            }
        }
    }

    @Test
    fun `outgoing large file text keeps its spacing`() {
        for (scale in listOf(1.5f, 2f)) {
            for (showThumbnail in listOf(false, true)) {
                assertContentCentered(R.layout.sceyt_item_out_file_message, showThumbnail, scale)
            }
        }
    }

    private fun assertContentCentered(layoutId: Int, showThumbnail: Boolean, textScale: Float = 1f) {
        val context = ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.SceytAppTheme)
        for (direction in listOf(View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL)) {
            for (withCaption in listOf(false, true)) {
                val row = LayoutInflater.from(context).inflate(layoutId, null, false)
                row.layoutDirection = direction
                row.findViewById<View>(R.id.icFile).isVisible = !showThumbnail
                row.findViewById<View>(R.id.fileThumb).isVisible = showThumbnail
                val body = row.findViewById<TextView>(R.id.messageBody).apply {
                    text = "Attached file"
                    isVisible = withCaption
                }
                val name = row.findViewById<TextView>(R.id.tvFileName).apply {
                    text = "Quarterly report.pdf"
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize * textScale)
                }
                val size = row.findViewById<TextView>(R.id.tvFileSize).apply {
                    text = "67 KB"
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize * textScale)
                }
                row.findViewById<DecoratedTextView>(R.id.messageDate).setText("19:30", false)

                row.measure(
                    View.MeasureSpec.makeMeasureSpec(392, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                )
                row.layout(0, 0, row.measuredWidth, row.measuredHeight)

                val preview = row.findViewById<View>(R.id.filePreviewContainer)
                val bubble = row.findViewById<View>(R.id.layoutDetails)
                val clickTarget = row.findViewById<View>(R.id.viewHandleClick)
                val textCenter = (name.top + size.bottom) / 2f
                val previewCenter = (preview.top + preview.bottom) / 2f
                val scenario = "layout=$layoutId thumbnail=$showThumbnail caption=$withCaption " +
                    "direction=$direction textScale=$textScale"
                assertWithMessage(scenario)
                    .that(abs(textCenter - previewCenter)).isAtMost(1f)
                assertWithMessage("$scenario filename must keep its top spacing")
                    .that(name.top - body.bottom).isAtLeast(8)
                assertWithMessage("$scenario file size must keep its bottom spacing")
                    .that(bubble.height - size.bottom).isAtLeast(8)
                assertWithMessage("$scenario filename and preview must open the attachment")
                    .that(clickTarget.top).isAtMost(minOf(name.top, preview.top))
                assertWithMessage("$scenario file size and preview must open the attachment")
                    .that(clickTarget.bottom).isAtLeast(maxOf(size.bottom, preview.bottom))
            }
        }
    }
}
