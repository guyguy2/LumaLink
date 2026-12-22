package com.happypuppy.lumalink.ui.components

import androidx.compose.runtime.Composable
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.pack_10x10_name
import com.happypuppy.lumalink.resources.pack_5x5_name
import com.happypuppy.lumalink.resources.pack_6x6_name
import com.happypuppy.lumalink.resources.pack_7x7_name
import com.happypuppy.lumalink.resources.pack_8x8_name
import com.happypuppy.lumalink.resources.pack_9x9_name
import org.jetbrains.compose.resources.stringResource

@Composable
fun packDisplayName(packId: String): String = when (packId) {
    "pack_5x5" -> stringResource(Res.string.pack_5x5_name)
    "pack_6x6" -> stringResource(Res.string.pack_6x6_name)
    "pack_7x7" -> stringResource(Res.string.pack_7x7_name)
    "pack_8x8" -> stringResource(Res.string.pack_8x8_name)
    "pack_9x9" -> stringResource(Res.string.pack_9x9_name)
    "pack_10x10" -> stringResource(Res.string.pack_10x10_name)
    else -> stringResource(Res.string.pack_5x5_name)
}
