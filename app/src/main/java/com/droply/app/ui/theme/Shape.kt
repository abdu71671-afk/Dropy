package com.droply.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object DroplyRadii {
    val Xs = 6.dp
    val Sm = 10.dp
    val Md = 14.dp
    val Card = 16.dp
    val Sheet = 24.dp
    val Pill = 999.dp
}

object DroplySpacing {
    val Xxs = 2.dp
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 20.dp
    val Xxl = 24.dp
    val Xxxl = 32.dp
}

val DroplyShapes = Shapes(
    extraSmall = RoundedCornerShape(DroplyRadii.Xs),
    small = RoundedCornerShape(DroplyRadii.Sm),
    medium = RoundedCornerShape(DroplyRadii.Card),
    large = RoundedCornerShape(DroplyRadii.Sheet),
    extraLarge = RoundedCornerShape(DroplyRadii.Pill)
)
