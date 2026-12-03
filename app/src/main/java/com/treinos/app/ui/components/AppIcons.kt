package com.treinos.app.ui.components

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Ícones do player de mobilidade (H3-32) que não existem em
 * `material-icons-core`. Desenhados como [ImageVector] local para não adicionar
 * `material-icons-extended` — o release não usa minify e o pacote inflaria o APK.
 * Os traços são os mesmos do Material Design (24 dp).
 */
object AppIcons {
    val Pause: ImageVector
        get() {
            if (_pause != null) return _pause!!
            _pause = materialIcon(name = "AppIcons.Pause") {
                materialPath {
                    moveTo(6.0f, 19.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(-14.0f)
                    horizontalLineToRelative(-4.0f)
                    verticalLineToRelative(14.0f)
                    close()
                    moveTo(14.0f, 5.0f)
                    verticalLineToRelative(14.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(-14.0f)
                    horizontalLineToRelative(-4.0f)
                    close()
                }
            }
            return _pause!!
        }
    private var _pause: ImageVector? = null

    val SkipNext: ImageVector
        get() {
            if (_skipNext != null) return _skipNext!!
            _skipNext = materialIcon(name = "AppIcons.SkipNext") {
                materialPath {
                    moveTo(6.0f, 18.0f)
                    lineToRelative(8.5f, -6.0f)
                    lineToRelative(-8.5f, -6.0f)
                    verticalLineToRelative(12.0f)
                    close()
                    moveTo(16.0f, 6.0f)
                    verticalLineToRelative(12.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(-12.0f)
                    horizontalLineToRelative(-2.0f)
                    close()
                }
            }
            return _skipNext!!
        }
    private var _skipNext: ImageVector? = null

    val SkipPrevious: ImageVector
        get() {
            if (_skipPrevious != null) return _skipPrevious!!
            _skipPrevious = materialIcon(name = "AppIcons.SkipPrevious") {
                materialPath {
                    moveTo(6.0f, 6.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(12.0f)
                    horizontalLineTo(6.0f)
                    close()
                    moveTo(9.5f, 12.0f)
                    lineToRelative(8.5f, 6.0f)
                    verticalLineTo(6.0f)
                    close()
                }
            }
            return _skipPrevious!!
        }
    private var _skipPrevious: ImageVector? = null

    /** Respiração / diafragmática: três linhas de ar. Material-style 24 dp. */
    val Air: ImageVector
        get() {
            if (_air != null) return _air!!
            _air = materialIcon(name = "AppIcons.Air") {
                materialPath {
                    moveTo(3.0f, 6.5f)
                    horizontalLineToRelative(9.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(-9.0f)
                    close()
                    moveTo(3.0f, 11.5f)
                    horizontalLineToRelative(11.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(-11.0f)
                    close()
                    moveTo(3.0f, 16.5f)
                    horizontalLineToRelative(7.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(-7.0f)
                    close()
                    moveTo(14.0f, 5.0f)
                    curveTo(17.0f, 5.0f, 17.0f, 9.0f, 14.0f, 9.0f)
                    verticalLineToRelative(-0.5f)
                    curveTo(15.5f, 8.5f, 15.5f, 5.5f, 14.0f, 5.5f)
                    close()
                    moveTo(17.0f, 12.0f)
                    curveTo(19.0f, 12.0f, 20.0f, 14.0f, 18.0f, 15.0f)
                    horizontalLineToRelative(-0.5f)
                    curveTo(18.5f, 14.3f, 18.0f, 13.5f, 17.0f, 13.5f)
                    close()
                    moveTo(13.0f, 17.0f)
                    curveTo(15.0f, 17.0f, 15.0f, 21.0f, 12.0f, 21.0f)
                    curveTo(9.0f, 21.0f, 9.0f, 17.0f, 11.0f, 17.0f)
                    horizontalLineToRelative(0.5f)
                    curveTo(10.5f, 18.5f, 11.5f, 19.5f, 12.0f, 19.5f)
                    curveTo(12.5f, 19.5f, 13.5f, 18.5f, 13.5f, 17.0f)
                    close()
                }
            }
            return _air!!
        }
    private var _air: ImageVector? = null

    /** Aquecimento / mobilidade / postura: pessoa em posição de concentração. Material-style 24 dp. */
    val SelfImprovement: ImageVector
        get() {
            if (_selfImprovement != null) return _selfImprovement!!
            _selfImprovement = materialIcon(name = "AppIcons.SelfImprovement") {
                materialPath {
                    moveTo(12.0f, 3.0f)
                    curveTo(13.66f, 3.0f, 15.0f, 4.34f, 15.0f, 6.0f)
                    curveTo(15.0f, 7.66f, 13.66f, 9.0f, 12.0f, 9.0f)
                    curveTo(10.34f, 9.0f, 9.0f, 7.66f, 9.0f, 6.0f)
                    curveTo(9.0f, 4.34f, 10.34f, 3.0f, 12.0f, 3.0f)
                    close()
                    moveTo(12.0f, 10.0f)
                    curveTo(9.0f, 10.0f, 6.0f, 12.0f, 5.0f, 15.0f)
                    horizontalLineToRelative(1.8f)
                    curveTo(7.6f, 12.6f, 9.6f, 11.5f, 12.0f, 11.5f)
                    curveTo(14.4f, 11.5f, 16.4f, 12.6f, 17.2f, 15.0f)
                    horizontalLineToRelative(1.8f)
                    curveTo(18.0f, 12.0f, 15.0f, 10.0f, 12.0f, 10.0f)
                    close()
                    moveTo(5.0f, 15.0f)
                    curveTo(5.0f, 18.0f, 8.0f, 20.0f, 12.0f, 20.0f)
                    curveTo(16.0f, 20.0f, 19.0f, 18.0f, 19.0f, 15.0f)
                    horizontalLineToRelative(-2.0f)
                    curveTo(17.0f, 17.0f, 15.0f, 18.5f, 12.0f, 18.5f)
                    curveTo(9.0f, 18.5f, 7.0f, 17.0f, 7.0f, 15.0f)
                    close()
                }
            }
            return _selfImprovement!!
        }
    private var _selfImprovement: ImageVector? = null
}