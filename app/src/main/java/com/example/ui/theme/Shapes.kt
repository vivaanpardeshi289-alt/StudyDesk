package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val StudyDeckShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

val ExpressiveHeroShape = RoundedCornerShape(
    topStart = 32.dp,
    topEnd = 32.dp,
    bottomStart = 18.dp,
    bottomEnd = 32.dp
)

val FolderTabCardShape = RoundedCornerShape(
    topStart = 10.dp,
    topEnd = 28.dp,
    bottomStart = 28.dp,
    bottomEnd = 28.dp
)
