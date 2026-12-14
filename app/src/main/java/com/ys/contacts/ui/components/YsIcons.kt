package com.ys.contacts.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * A hand-drawn line-icon set on a 24dp grid at a 1.75dp stroke.
 *
 * Same reasoning as YS-Calendar: material-icons-extended is ten thousand
 * classes of path data and the single largest cost in a cold start, and a set
 * drawn together has one optical weight instead of the borrowed look of mixing
 * Material, Samsung and Font Awesome glyphs in one screen.
 */
object YsIcons {

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.stroked(width: Float = 1.75f, block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    private fun ImageVector.Builder.solid(block: PathBuilder.() -> Unit) {
        path(fill = SolidColor(Color.Black), pathBuilder = block)
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, true, true, cx + r, cy)
        arcTo(r, r, 0f, true, true, cx - r, cy)
        close()
    }

    private fun PathBuilder.dot(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, true, true, cx + r, cy)
        arcTo(r, r, 0f, true, true, cx - r, cy)
        close()
    }

    private fun PathBuilder.roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        moveTo(x + r, y)
        lineTo(x + w - r, y)
        arcTo(r, r, 0f, false, true, x + w, y + r)
        lineTo(x + w, y + h - r)
        arcTo(r, r, 0f, false, true, x + w - r, y + h)
        lineTo(x + r, y + h)
        arcTo(r, r, 0f, false, true, x, y + h - r)
        lineTo(x, y + r)
        arcTo(r, r, 0f, false, true, x + r, y)
        close()
    }

    private fun PathBuilder.line(x1: Float, y1: Float, x2: Float, y2: Float) {
        moveTo(x1, y1); lineTo(x2, y2)
    }

    // ---------------------------------------------------------------- chrome

    val Search: ImageVector by lazy {
        icon("search") {
            stroked {
                circle(10.6f, 10.6f, 6.6f)
                line(15.4f, 15.4f, 20.4f, 20.4f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("plus") {
            stroked(1.9f) {
                line(12f, 5f, 12f, 19f)
                line(5f, 12f, 19f, 12f)
            }
        }
    }

    val Back: ImageVector by lazy {
        icon("back") {
            stroked(1.9f) {
                moveTo(14.6f, 5.2f); lineTo(7.8f, 12f); lineTo(14.6f, 18.8f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("chevron") {
            stroked(1.8f) {
                moveTo(9.4f, 5.2f); lineTo(16.2f, 12f); lineTo(9.4f, 18.8f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("close") {
            stroked(1.9f) {
                line(6.2f, 6.2f, 17.8f, 17.8f)
                line(17.8f, 6.2f, 6.2f, 17.8f)
            }
        }
    }

    val More: ImageVector by lazy {
        icon("more") {
            solid {
                dot(12f, 5.4f, 1.65f)
                dot(12f, 12f, 1.65f)
                dot(12f, 18.6f, 1.65f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("check") {
            stroked(2f) { moveTo(4.8f, 12.6f); lineTo(9.6f, 17.4f); lineTo(19.2f, 6.6f) }
        }
    }

    val CheckDouble: ImageVector by lazy {
        icon("check_double") {
            stroked(1.8f) {
                moveTo(2.4f, 12.4f); lineTo(6.6f, 16.6f); lineTo(14.4f, 7.4f)
                moveTo(9.6f, 16.6f); lineTo(11.4f, 18.4f); lineTo(21.6f, 6.4f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        icon("clock") {
            stroked(1.7f) {
                circle(12f, 12f, 8.4f)
                moveTo(12f, 7.2f); lineTo(12f, 12.2f); lineTo(15.6f, 14.4f)
            }
        }
    }

    val Alert: ImageVector by lazy {
        icon("alert") {
            stroked(1.7f) {
                circle(12f, 12f, 8.4f)
                line(12f, 7.4f, 12f, 13f)
                dot(12f, 16.4f, 0.95f)
            }
        }
    }

    val Info: ImageVector by lazy {
        icon("info") {
            stroked(1.7f) {
                circle(12f, 12f, 8.4f)
                line(12f, 11.2f, 12f, 16.4f)
                dot(12f, 7.9f, 0.95f)
            }
        }
    }

    // --------------------------------------------------------------- sending

    val Send: ImageVector by lazy {
        icon("send") {
            stroked(1.75f) {
                moveTo(4.4f, 11.8f)
                lineTo(19.6f, 4.4f)
                lineTo(14.4f, 19.6f)
                lineTo(11.3f, 13.1f)
                close()
                line(11.3f, 13.1f, 19.6f, 4.4f)
            }
        }
    }

    val Attach: ImageVector by lazy {
        icon("attach") {
            stroked(1.7f) {
                moveTo(18.2f, 10.8f)
                lineTo(11.3f, 17.7f)
                quadTo(8.8f, 20.2f, 6.3f, 17.7f)
                quadTo(3.8f, 15.2f, 6.3f, 12.7f)
                lineTo(13.5f, 5.5f)
                quadTo(15.2f, 3.8f, 16.9f, 5.5f)
                quadTo(18.6f, 7.2f, 16.9f, 8.9f)
                lineTo(10.1f, 15.7f)
                quadTo(9.2f, 16.6f, 8.3f, 15.7f)
                quadTo(7.4f, 14.8f, 8.3f, 13.9f)
                lineTo(14.1f, 8.1f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        icon("camera") {
            stroked(1.7f) {
                roundRect(3.2f, 6.4f, 17.6f, 13.2f, 3.2f)
                circle(12f, 13f, 3.4f)
                moveTo(8.6f, 6.4f); lineTo(9.8f, 4.2f); lineTo(14.2f, 4.2f); lineTo(15.4f, 6.4f)
            }
        }
    }

    val Image: ImageVector by lazy {
        icon("image") {
            stroked(1.7f) {
                roundRect(3.2f, 4.6f, 17.6f, 14.8f, 3.2f)
                circle(8.4f, 9.4f, 1.5f)
                moveTo(5.2f, 17.6f); lineTo(10.4f, 12.4f); lineTo(13.8f, 15.8f)
                lineTo(16.2f, 13.4f); lineTo(20.2f, 17.4f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        icon("mic") {
            stroked(1.7f) {
                roundRect(9.2f, 3f, 5.6f, 10.6f, 2.8f)
                moveTo(5.4f, 11.6f)
                quadTo(5.4f, 18.4f, 12f, 18.4f)
                quadTo(18.6f, 18.4f, 18.6f, 11.6f)
                line(12f, 18.6f, 12f, 21.2f)
            }
        }
    }

    val Play: ImageVector by lazy {
        icon("play") {
            solid {
                moveTo(8.4f, 5.2f); lineTo(19f, 12f); lineTo(8.4f, 18.8f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("pause") {
            solid {
                roundRect(7.4f, 5f, 3.4f, 14f, 1.4f)
                roundRect(13.2f, 5f, 3.4f, 14f, 1.4f)
            }
        }
    }

    val Document: ImageVector by lazy {
        icon("document") {
            stroked(1.7f) {
                moveTo(6.4f, 3.4f)
                lineTo(13.4f, 3.4f)
                lineTo(18f, 8f)
                lineTo(18f, 19.2f)
                arcTo(1.6f, 1.6f, 0f, false, true, 16.4f, 20.8f)
                lineTo(7.6f, 20.8f)
                arcTo(1.6f, 1.6f, 0f, false, true, 6f, 19.2f)
                lineTo(6f, 5f)
                arcTo(1.6f, 1.6f, 0f, false, true, 7.6f, 3.4f)
                close()
                moveTo(13.4f, 3.6f); lineTo(13.4f, 8.2f); lineTo(17.8f, 8.2f)
            }
        }
    }

    // ------------------------------------------------------------- list rows

    val Pin: ImageVector by lazy {
        icon("pin") {
            stroked(1.7f) {
                moveTo(9.2f, 3.6f); lineTo(14.8f, 3.6f); lineTo(14.8f, 7.2f)
                lineTo(17.4f, 9.8f); lineTo(17.4f, 12.2f); lineTo(6.6f, 12.2f)
                lineTo(6.6f, 9.8f); lineTo(9.2f, 7.2f); close()
                line(12f, 12.4f, 12f, 20.4f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        icon("bell") {
            stroked(1.7f) {
                moveTo(6.4f, 17.2f)
                lineTo(17.6f, 17.2f)
                lineTo(17.6f, 12.4f)
                arcTo(5.6f, 5.6f, 0f, true, false, 6.4f, 12.4f)
                close()
                moveTo(10.2f, 20f); lineTo(13.8f, 20f)
                line(12f, 4.2f, 12f, 3.2f)
            }
        }
    }

    val BellOff: ImageVector by lazy {
        icon("bell_off") {
            stroked(1.7f) {
                moveTo(6.4f, 17.2f)
                lineTo(17.6f, 17.2f)
                lineTo(17.6f, 12.4f)
                arcTo(5.6f, 5.6f, 0f, true, false, 6.4f, 12.4f)
                close()
                moveTo(10.2f, 20f); lineTo(13.8f, 20f)
                line(4.6f, 20.2f, 19.4f, 3.8f)
            }
        }
    }

    val Archive: ImageVector by lazy {
        icon("archive") {
            stroked(1.7f) {
                roundRect(3.4f, 3.8f, 17.2f, 4.8f, 1.9f)
                moveTo(4.8f, 8.6f); lineTo(4.8f, 18.4f)
                arcTo(2f, 2f, 0f, false, false, 6.8f, 20.4f)
                lineTo(17.2f, 20.4f)
                arcTo(2f, 2f, 0f, false, false, 19.2f, 18.4f)
                lineTo(19.2f, 8.6f)
                line(9.4f, 12.6f, 14.6f, 12.6f)
            }
        }
    }

    val Unarchive: ImageVector by lazy {
        icon("unarchive") {
            stroked(1.7f) {
                roundRect(3.4f, 3.8f, 17.2f, 4.8f, 1.9f)
                moveTo(4.8f, 8.6f); lineTo(4.8f, 18.4f)
                arcTo(2f, 2f, 0f, false, false, 6.8f, 20.4f)
                lineTo(17.2f, 20.4f)
                arcTo(2f, 2f, 0f, false, false, 19.2f, 18.4f)
                lineTo(19.2f, 8.6f)
                moveTo(9.2f, 14.4f); lineTo(12f, 11.4f); lineTo(14.8f, 14.4f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        icon("trash") {
            stroked(1.7f) {
                line(4.2f, 6.6f, 19.8f, 6.6f)
                moveTo(6.8f, 6.6f)
                lineTo(7.6f, 19.2f)
                arcTo(1.9f, 1.9f, 0f, false, false, 9.5f, 21f)
                lineTo(14.5f, 21f)
                arcTo(1.9f, 1.9f, 0f, false, false, 16.4f, 19.2f)
                lineTo(17.2f, 6.6f)
                moveTo(9.6f, 6.6f); lineTo(9.6f, 4f); lineTo(14.4f, 4f); lineTo(14.4f, 6.6f)
                line(10.4f, 10f, 10.6f, 17.6f)
                line(13.6f, 10f, 13.4f, 17.6f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        icon("copy") {
            stroked(1.7f) {
                roundRect(8.6f, 8.6f, 11.8f, 11.8f, 2.8f)
                moveTo(15.4f, 5.6f)
                lineTo(7.4f, 5.6f)
                arcTo(2.6f, 2.6f, 0f, false, false, 4.8f, 8.2f)
                lineTo(4.8f, 16.2f)
            }
        }
    }

    val Forward: ImageVector by lazy {
        icon("forward") {
            stroked(1.7f) {
                moveTo(13.6f, 6.4f); lineTo(19.8f, 12f); lineTo(13.6f, 17.6f)
                moveTo(19.4f, 12f)
                lineTo(9.6f, 12f)
                arcTo(4.6f, 4.6f, 0f, false, false, 5f, 16.6f)
                lineTo(5f, 19.4f)
            }
        }
    }

    val Star: ImageVector by lazy {
        icon("star") {
            stroked(1.7f) {
                moveTo(12f, 3.6f)
                lineTo(14.6f, 9.2f)
                lineTo(20.6f, 10f)
                lineTo(16.2f, 14.2f)
                lineTo(17.4f, 20.2f)
                lineTo(12f, 17.2f)
                lineTo(6.6f, 20.2f)
                lineTo(7.8f, 14.2f)
                lineTo(3.4f, 10f)
                lineTo(9.4f, 9.2f)
                close()
            }
        }
    }

    val Person: ImageVector by lazy {
        icon("person") {
            stroked(1.7f) {
                circle(12f, 8.4f, 3.9f)
                moveTo(4.8f, 20.4f)
                arcTo(7.2f, 7.2f, 0f, false, true, 19.2f, 20.4f)
            }
        }
    }

    val Group: ImageVector by lazy {
        icon("group") {
            stroked(1.7f) {
                circle(9.2f, 8.6f, 3.3f)
                moveTo(2.8f, 20f)
                arcTo(6.4f, 6.4f, 0f, false, true, 15.6f, 20f)
                moveTo(16.2f, 5.6f)
                arcTo(3f, 3f, 0f, false, true, 16.2f, 11.6f)
                moveTo(16.8f, 14.6f)
                arcTo(5f, 5f, 0f, false, true, 21.4f, 19.4f)
            }
        }
    }

    val Phone: ImageVector by lazy {
        icon("phone") {
            stroked(1.7f) {
                moveTo(8.2f, 3.6f)
                lineTo(10.8f, 7.8f)
                lineTo(8.6f, 10f)
                arcTo(12.4f, 12.4f, 0f, false, false, 14f, 15.4f)
                lineTo(16.2f, 13.2f)
                lineTo(20.4f, 15.8f)
                lineTo(19.8f, 19.2f)
                arcTo(2f, 2f, 0f, false, true, 17.6f, 20.8f)
                arcTo(16.6f, 16.6f, 0f, false, true, 3.2f, 6.4f)
                arcTo(2f, 2f, 0f, false, true, 4.8f, 4.2f)
                close()
            }
        }
    }

    val Block: ImageVector by lazy {
        icon("block") {
            stroked(1.7f) {
                circle(12f, 12f, 8.4f)
                line(6.1f, 6.1f, 17.9f, 17.9f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("settings") {
            stroked(1.7f) {
                line(3.4f, 8f, 20.6f, 8f)
                circle(9.2f, 8f, 2.5f)
                line(3.4f, 16f, 20.6f, 16f)
                circle(15.2f, 16f, 2.5f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        icon("palette") {
            stroked(1.7f) {
                circle(12f, 12f, 8.4f)
                dot(9f, 9.2f, 1.15f)
                dot(14.8f, 8.6f, 1.15f)
                dot(9.4f, 14.6f, 1.15f)
                moveTo(13.4f, 20.2f)
                arcTo(3.4f, 3.4f, 0f, false, true, 14.2f, 13.6f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        icon("shield") {
            stroked(1.7f) {
                moveTo(12f, 3.2f)
                lineTo(19.4f, 6f)
                lineTo(19.4f, 12.2f)
                arcTo(8f, 8f, 0f, false, true, 12f, 20.8f)
                arcTo(8f, 8f, 0f, false, true, 4.6f, 12.2f)
                lineTo(4.6f, 6f)
                close()
                moveTo(9.2f, 11.8f); lineTo(11.4f, 14f); lineTo(15.2f, 9.8f)
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("download") {
            stroked(1.7f) {
                line(12f, 3.8f, 12f, 15.2f)
                moveTo(7.6f, 10.8f); lineTo(12f, 15.2f); lineTo(16.4f, 10.8f)
                moveTo(4.6f, 18.4f)
                lineTo(4.6f, 19.4f)
                arcTo(1.6f, 1.6f, 0f, false, false, 6.2f, 21f)
                lineTo(17.8f, 21f)
                arcTo(1.6f, 1.6f, 0f, false, false, 19.4f, 19.4f)
                lineTo(19.4f, 18.4f)
            }
        }
    }

    val Emoji: ImageVector by lazy {
        icon("emoji") {
            stroked(1.7f) {
                circle(12f, 12f, 8.4f)
                dot(9.2f, 9.8f, 1.05f)
                dot(14.8f, 9.8f, 1.05f)
                moveTo(8.4f, 14.2f)
                quadTo(12f, 17.6f, 15.6f, 14.2f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        icon("edit") {
            stroked(1.7f) {
                moveTo(4.4f, 19.6f); lineTo(5.2f, 15.2f); lineTo(15.8f, 4.6f)
                arcTo(2f, 2f, 0f, false, true, 18.6f, 4.6f)
                lineTo(19.4f, 5.4f)
                arcTo(2f, 2f, 0f, false, true, 19.4f, 8.2f)
                lineTo(8.8f, 18.8f)
                close()
                line(14.2f, 6.2f, 17.8f, 9.8f)
            }
        }
    }

    val Envelope: ImageVector by lazy {
        icon("envelope") {
            stroked(1.7f) {
                roundRect(3.4f, 6.2f, 17.2f, 12.6f, 2.8f)
                moveTo(4.6f, 7.8f); lineTo(12f, 13.2f); lineTo(19.4f, 7.8f)
            }
        }
    }

    /**
     * The same envelope with a filled dot where the flap meets it: "unread".
     *
     * A solid badge rather than an outline, because at 20dp the difference
     * between an open and a closed envelope is one pixel of stroke, and this
     * action sits next to "mark as read" in the same menu.
     */
    val MailUnread: ImageVector by lazy {
        icon("mail_unread") {
            stroked(1.7f) {
                roundRect(3.4f, 6.2f, 17.2f, 12.6f, 2.8f)
                moveTo(4.6f, 7.8f); lineTo(12f, 13.2f); lineTo(19.4f, 7.8f)
            }
            solid {
                circle(18.4f, 5.6f, 2.5f)
            }
        }
    }

    val Message: ImageVector by lazy {
        icon("message") {
            stroked(1.7f) {
                moveTo(4.2f, 11.4f)
                arcTo(7.8f, 7.4f, 0f, false, true, 12f, 4.2f)
                arcTo(7.8f, 7.4f, 0f, false, true, 19.8f, 11.4f)
                arcTo(7.8f, 7.4f, 0f, false, true, 12f, 18.6f)
                lineTo(6.6f, 20.6f)
                lineTo(7.4f, 16.6f)
                arcTo(7.4f, 7f, 0f, false, true, 4.2f, 11.4f)
                close()
                dot(8.8f, 11.4f, 1f)
                dot(12f, 11.4f, 1f)
                dot(15.2f, 11.4f, 1f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        icon("sun") {
            stroked(1.7f) {
                circle(12f, 12f, 4f)
                line(12f, 2.6f, 12f, 4.6f)
                line(12f, 19.4f, 12f, 21.4f)
                line(2.6f, 12f, 4.6f, 12f)
                line(19.4f, 12f, 21.4f, 12f)
                line(5.4f, 5.4f, 6.8f, 6.8f)
                line(17.2f, 17.2f, 18.6f, 18.6f)
                line(18.6f, 5.4f, 17.2f, 6.8f)
                line(6.8f, 17.2f, 5.4f, 18.6f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        icon("moon") {
            stroked(1.7f) {
                moveTo(20f, 14.4f)
                arcTo(8.4f, 8.4f, 0f, false, true, 9.6f, 4f)
                arcTo(8.6f, 8.6f, 0f, true, false, 20f, 14.4f)
                close()
            }
        }
    }

    val Tune: ImageVector by lazy {
        icon("tune") {
            stroked(1.7f) {
                line(3.6f, 7f, 9f, 7f)
                line(14f, 7f, 20.4f, 7f)
                circle(11.5f, 7f, 2.4f)
                line(3.6f, 17f, 6.4f, 17f)
                line(11.4f, 17f, 20.4f, 17f)
                circle(8.9f, 17f, 2.4f)
            }
        }
    }

    val Sort: ImageVector by lazy {
        icon("sort") {
            stroked(1.7f) {
                line(4f, 6.6f, 20f, 6.6f)
                line(4f, 12f, 15.4f, 12f)
                line(4f, 17.4f, 10.8f, 17.4f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon("lock") {
            stroked(1.7f) {
                roundRect(4.8f, 10.4f, 14.4f, 10f, 3f)
                moveTo(8f, 10.4f)
                lineTo(8f, 7.6f)
                arcTo(4f, 4f, 0f, false, true, 16f, 7.6f)
                lineTo(16f, 10.4f)
                line(12f, 14.4f, 12f, 16.6f)
            }
        }
    }

    val ArrowOut: ImageVector by lazy {
        icon("arrow_out") {
            stroked(1.7f) {
                moveTo(8.4f, 15.6f); lineTo(15.6f, 8.4f)
                line(9.6f, 8.4f, 15.6f, 8.4f)
                line(15.6f, 14.4f, 15.6f, 8.4f)
            }
        }
    }

    val Contact: ImageVector by lazy {
        icon("contact") {
            stroked(1.7f) {
                roundRect(3.4f, 4.2f, 17.2f, 15.6f, 3f)
                circle(12f, 10f, 2.6f)
                moveTo(7.6f, 16.4f)
                arcTo(4.6f, 4.6f, 0f, false, true, 16.4f, 16.4f)
            }
        }
    }

    // ------------------------------------------------------- contacts & fields

    val StarFilled: ImageVector by lazy {
        icon("star_filled") {
            solid {
                moveTo(12f, 3.4f); lineTo(14.7f, 9.1f); lineTo(21f, 10f); lineTo(16.4f, 14.4f)
                lineTo(17.5f, 20.6f); lineTo(12f, 17.6f); lineTo(6.5f, 20.6f); lineTo(7.6f, 14.4f)
                lineTo(3f, 10f); lineTo(9.3f, 9.1f); close()
            }
        }
    }

    val Book: ImageVector by lazy {
        icon("book") {
            stroked(1.7f) {
                moveTo(5.2f, 4.2f)
                lineTo(17.6f, 4.2f)
                arcTo(2f, 2f, 0f, false, true, 19.6f, 6.2f)
                lineTo(19.6f, 19.8f)
                lineTo(7.2f, 19.8f)
                arcTo(2f, 2f, 0f, false, true, 5.2f, 17.8f)
                close()
                line(5.2f, 17.8f, 5.2f, 6.2f)
                arcTo(2f, 2f, 0f, false, true, 7.2f, 4.2f)
                line(9f, 8f, 15.8f, 8f)
            }
        }
    }

    val Label: ImageVector by lazy {
        icon("label") {
            stroked(1.7f) {
                moveTo(3.8f, 6.2f)
                arcTo(2f, 2f, 0f, false, true, 5.8f, 4.2f)
                lineTo(12.6f, 4.2f)
                lineTo(20.2f, 11.8f)
                arcTo(1.8f, 1.8f, 0f, false, true, 20.2f, 14.4f)
                lineTo(14.4f, 20.2f)
                arcTo(1.8f, 1.8f, 0f, false, true, 11.8f, 20.2f)
                lineTo(4.2f, 12.6f)
                close()
                dot(8.2f, 8.6f, 1.15f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        icon("globe") {
            stroked(1.7f) {
                circle(12f, 12f, 8.4f)
                moveTo(3.8f, 12f); lineTo(20.2f, 12f)
                moveTo(12f, 3.6f)
                arcTo(12f, 8.4f, 0f, false, true, 12f, 20.4f)
                arcTo(12f, 8.4f, 0f, false, true, 12f, 3.6f)
            }
        }
    }

    val Location: ImageVector by lazy {
        icon("location") {
            stroked(1.7f) {
                moveTo(12f, 21f)
                arcTo(7f, 7f, 0f, false, true, 5f, 14f)
                arcTo(7.2f, 7.2f, 0f, true, true, 19f, 14f)
                arcTo(7f, 7f, 0f, false, true, 12f, 21f)
                close()
                circle(12f, 14f, 2.5f)
            }
        }
    }

    val Building: ImageVector by lazy {
        icon("building") {
            stroked(1.7f) {
                roundRect(4.6f, 3.8f, 14.8f, 17f, 1.8f)
                line(8.4f, 7.8f, 8.4f, 7.8f)
                line(15.6f, 7.8f, 15.6f, 7.8f)
                line(8.4f, 11.6f, 8.4f, 11.6f)
                line(15.6f, 11.6f, 15.6f, 11.6f)
                moveTo(9.6f, 20.8f); lineTo(9.6f, 16.4f); lineTo(14.4f, 16.4f); lineTo(14.4f, 20.8f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        icon("calendar") {
            stroked(1.7f) {
                roundRect(3.8f, 5.4f, 16.4f, 15.2f, 2.6f)
                line(3.8f, 9.8f, 20.2f, 9.8f)
                line(8.2f, 3.4f, 8.2f, 6.6f)
                line(15.8f, 3.4f, 15.8f, 6.6f)
            }
        }
    }

    val Note: ImageVector by lazy {
        icon("note") {
            stroked(1.7f) {
                moveTo(5.2f, 3.8f); lineTo(18.8f, 3.8f); lineTo(18.8f, 20.2f); lineTo(5.2f, 20.2f); close()
                line(8.2f, 8f, 15.8f, 8f)
                line(8.2f, 12f, 15.8f, 12f)
                line(8.2f, 16f, 13f, 16f)
            }
        }
    }

    val Share: ImageVector by lazy {
        icon("share") {
            stroked(1.7f) {
                circle(6f, 12f, 2.4f)
                circle(17.4f, 5.8f, 2.4f)
                circle(17.4f, 18.2f, 2.4f)
                line(8.2f, 10.9f, 15.3f, 6.8f)
                line(8.2f, 13.1f, 15.3f, 17.2f)
            }
        }
    }

    val Import: ImageVector by lazy {
        icon("import") {
            stroked(1.7f) {
                line(12f, 3.8f, 12f, 15.2f)
                moveTo(7.6f, 10.8f); lineTo(12f, 15.2f); lineTo(16.4f, 10.8f)
                moveTo(4.6f, 16.8f); lineTo(4.6f, 19.4f); arcTo(1.6f, 1.6f, 0f, false, false, 6.2f, 21f)
                lineTo(17.8f, 21f); arcTo(1.6f, 1.6f, 0f, false, false, 19.4f, 19.4f); lineTo(19.4f, 16.8f)
            }
        }
    }

    val Export: ImageVector by lazy {
        icon("export") {
            stroked(1.7f) {
                line(12f, 15.2f, 12f, 3.8f)
                moveTo(7.6f, 8.2f); lineTo(12f, 3.8f); lineTo(16.4f, 8.2f)
                moveTo(4.6f, 16.8f); lineTo(4.6f, 19.4f); arcTo(1.6f, 1.6f, 0f, false, false, 6.2f, 21f)
                lineTo(17.8f, 21f); arcTo(1.6f, 1.6f, 0f, false, false, 19.4f, 19.4f); lineTo(19.4f, 16.8f)
            }
        }
    }

    val Sim: ImageVector by lazy {
        icon("sim") {
            stroked(1.7f) {
                moveTo(6f, 3.6f); lineTo(14.2f, 3.6f); lineTo(19.4f, 8.8f); lineTo(19.4f, 18.6f)
                arcTo(2f, 2f, 0f, false, true, 17.4f, 20.6f); lineTo(6.6f, 20.6f)
                arcTo(2f, 2f, 0f, false, true, 4.6f, 18.6f); lineTo(4.6f, 5.2f)
                arcTo(1.6f, 1.6f, 0f, false, true, 6.2f, 3.6f); close()
                roundRect(8f, 11.6f, 8f, 6f, 1.4f)
                line(10.8f, 11.6f, 10.8f, 17.6f)
            }
        }
    }

    val Account: ImageVector by lazy {
        icon("account") {
            stroked(1.7f) {
                circle(12f, 8.4f, 3.8f)
                moveTo(4.8f, 20.4f); arcTo(7.2f, 7.2f, 0f, false, true, 19.2f, 20.4f)
                line(18f, 3.8f, 18f, 8.2f)
            }
        }
    }

    val Link: ImageVector by lazy {
        icon("link") {
            stroked(1.7f) {
                moveTo(9.6f, 14.4f); lineTo(14.4f, 9.6f)
                moveTo(7.8f, 16.2f); lineTo(6.2f, 17.8f)
                arcTo(3.6f, 3.6f, 0f, false, true, 1.2f, 12.8f)
                lineTo(5.6f, 8.4f)
                arcTo(3.6f, 3.6f, 0f, false, true, 10.6f, 8.4f)
                moveTo(16.2f, 7.8f); lineTo(17.8f, 6.2f)
                arcTo(3.6f, 3.6f, 0f, false, true, 22.8f, 11.2f)
                lineTo(18.4f, 15.6f)
                arcTo(3.6f, 3.6f, 0f, false, true, 13.4f, 15.6f)
            }
        }
    }

    val Unlink: ImageVector by lazy {
        icon("unlink") {
            stroked(1.7f) {
                moveTo(9.4f, 14.6f); lineTo(11.2f, 12.8f)
                moveTo(7.6f, 16.4f); lineTo(6.2f, 17.8f)
                arcTo(3.6f, 3.6f, 0f, false, true, 1.2f, 12.8f); lineTo(5.4f, 8.6f)
                arcTo(3.4f, 3.4f, 0f, false, true, 9.8f, 8.2f)
                moveTo(16.4f, 7.6f); lineTo(17.8f, 6.2f)
                arcTo(3.6f, 3.6f, 0f, false, true, 22.8f, 11.2f); lineTo(18.6f, 15.4f)
                arcTo(3.4f, 3.4f, 0f, false, true, 14.2f, 15.8f)
                line(4.4f, 4.4f, 19.6f, 19.6f)
            }
        }
    }

    val Ringtone: ImageVector by lazy {
        icon("ringtone") {
            stroked(1.7f) {
                circle(12f, 13.6f, 2.8f)
                moveTo(6.8f, 16.8f); arcTo(7.4f, 7.4f, 0f, false, true, 6.8f, 10.4f)
                moveTo(17.2f, 10.4f); arcTo(7.4f, 7.4f, 0f, false, true, 17.2f, 16.8f)
                moveTo(4.2f, 19.4f); arcTo(11f, 11f, 0f, false, true, 4.2f, 7.8f)
                moveTo(19.8f, 7.8f); arcTo(11f, 11f, 0f, false, true, 19.8f, 19.4f)
            }
        }
    }

    val Voicemail: ImageVector by lazy {
        icon("voicemail") {
            stroked(1.7f) {
                circle(6.4f, 12f, 3.8f)
                circle(17.6f, 12f, 3.8f)
                line(6.4f, 15.8f, 17.6f, 15.8f)
            }
        }
    }

    val Shortcut: ImageVector by lazy {
        icon("shortcut") {
            stroked(1.7f) {
                circle(12f, 12f, 8.4f)
                moveTo(12f, 7.4f); lineTo(12f, 12f); lineTo(15.4f, 14f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("refresh") {
            stroked(1.7f) {
                moveTo(19.6f, 12f)
                arcTo(7.6f, 7.6f, 0f, false, true, 5.2f, 16.6f)
                moveTo(4.4f, 12f)
                arcTo(7.6f, 7.6f, 0f, false, true, 18.8f, 7.4f)
                moveTo(18.8f, 3.4f); lineTo(18.8f, 7.6f); lineTo(14.6f, 7.6f)
                moveTo(5.2f, 20.6f); lineTo(5.2f, 16.4f); lineTo(9.4f, 16.4f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("chevron_down") {
            stroked(1.8f) {
                moveTo(5.2f, 9.4f); lineTo(12f, 16.2f); lineTo(18.8f, 9.4f)
            }
        }
    }

    val SelectAll: ImageVector by lazy {
        icon("select_all") {
            stroked(1.7f) {
                roundRect(3.8f, 3.8f, 16.4f, 16.4f, 3f)
                moveTo(8f, 12.2f); lineTo(10.8f, 15f); lineTo(16f, 9.4f)
            }
        }
    }

    val Gift: ImageVector by lazy {
        icon("gift") {
            stroked(1.7f) {
                roundRect(4.2f, 9f, 15.6f, 11f, 2f)
                line(4.2f, 12.6f, 19.8f, 12.6f)
                line(12f, 9f, 12f, 20f)
                moveTo(12f, 9f); arcTo(3.2f, 3.2f, 0f, false, true, 8.8f, 5.8f); arcTo(1.8f, 1.8f, 0f, false, true, 12f, 5.8f)
                arcTo(1.8f, 1.8f, 0f, false, true, 15.2f, 5.8f); arcTo(3.2f, 3.2f, 0f, false, true, 12f, 9f)
            }
        }
    }

    val At: ImageVector by lazy {
        icon("at") {
            stroked(1.7f) {
                circle(12f, 12f, 3.6f)
                moveTo(15.6f, 8.6f); lineTo(15.6f, 13.4f)
                arcTo(2.4f, 2.4f, 0f, false, false, 20.4f, 13.4f)
                lineTo(20.4f, 12f)
                arcTo(8.4f, 8.4f, 0f, true, false, 16.8f, 18.8f)
            }
        }
    }
}
