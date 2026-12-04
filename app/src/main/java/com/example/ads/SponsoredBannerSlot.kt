package com.example.ads

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedDark
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold

object DirectLinkSponsorManager {
    fun resolveConfiguredUrl(): String? {
        val raw = BuildConfig.ADSTERRA_DIRECT_LINK.trim()
        if (raw.isEmpty() || raw == "YOUR_ADSTERRA_DIRECT_LINK") return null
        val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase().orEmpty()
        val host = parsed.host?.trim().orEmpty()
        return if ((scheme == "https" || scheme == "http") && host.isNotEmpty()) raw else null
    }

    fun isConfigured(): Boolean = resolveConfiguredUrl() != null

    fun openSponsoredLink(context: Context): Boolean {
        val url = resolveConfiguredUrl() ?: return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

@Composable
fun SponsoredBannerSlot(
    isFeaturedCard: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    if (!DirectLinkSponsorManager.isConfigured()) return

    val context = LocalContext.current
    val openLink = {
        DirectLinkSponsorManager.openSponsoredLink(context)
        Unit
    }

    val bannerBrush = Brush.horizontalGradient(
        colors = listOf(
            CrimsonRedDark.copy(alpha = 0.24f),
            DeepCharcoal,
            ElevatedCharcoal,
        ),
    )

    if (isFeaturedCard) {
        Surface(
            onClick = openLink,
            shape = RoundedCornerShape(16.dp),
            color = DeepCharcoal,
            border = BorderStroke(1.dp, YellowGold.copy(alpha = 0.35f)),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .minimumInteractiveComponentSize()
                .testTag(testTag),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerBrush)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .background(YellowGold.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.sponsored_badge).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = YellowGold,
                            )
                        }
                        Text(
                            text = stringResource(R.string.sponsored_partner_tag),
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSilver,
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = YellowGold,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.sponsored_featured_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                )

                Text(
                    text = stringResource(R.string.sponsored_featured_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                )

                Button(
                    onClick = openLink,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonRed,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("${testTag}_cta"),
                ) {
                    Text(
                        text = stringResource(R.string.sponsored_featured_cta),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    } else {
        Surface(
            onClick = openLink,
            shape = RoundedCornerShape(14.dp),
            color = DeepCharcoal,
            border = BorderStroke(1.dp, SubtleBorder),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .minimumInteractiveComponentSize()
                .testTag(testTag),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerBrush)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(CrimsonRed.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = YellowGold,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .background(YellowGold, RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.sponsored_badge).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PitchBlack,
                            )
                        }
                        Text(
                            text = stringResource(R.string.sponsored_compact_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = stringResource(R.string.sponsored_compact_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = openLink,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, YellowGold.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ElevatedCharcoal,
                        contentColor = YellowGold,
                    ),
                    modifier = Modifier
                        .height(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTag}_cta"),
                ) {
                    Text(
                        text = stringResource(R.string.sponsored_compact_cta),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
