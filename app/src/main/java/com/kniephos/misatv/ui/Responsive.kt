package com.kniephos.misatv.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 手机 / TV 响应式判断：宽度小于 600dp 视为手机（含折叠屏单屏）。 */
@Composable
fun isPhone(): Boolean = LocalConfiguration.current.screenWidthDp < 600

@Composable
fun screenPadding(): Dp = if (isPhone()) 16.dp else 48.dp

@Composable
fun cardWidth(): Dp = if (isPhone()) 132.dp else 190.dp

@Composable
fun cardHeight(): Dp = if (isPhone()) 186.dp else 260.dp

@Composable
fun gridMinWidth(): Dp = if (isPhone()) 120.dp else 190.dp

@Composable
fun heroHeight(): Dp = if (isPhone()) 200.dp else 320.dp
