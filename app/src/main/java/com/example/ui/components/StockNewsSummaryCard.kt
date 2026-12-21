package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.NewsSentimentTone
import com.example.ai.StockNewsUiState
import com.example.factcheck.SourceTier
import com.example.factcheck.SourceWhitelistRegistry
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.themedSurfaceCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Stock Detail Latest News + Gemini 3-Line AI Summary Card with Bullish/Neutral/Bearish Tone Badge.
 * Fully driven by LocalAppTokens so v4 Glacial Nordic stays red-free while v3/v2 use their own palettes.
 */
@Composable
fun StockNewsSummaryCard(
    symbol: String,
    newsState: StockNewsUiState,
    hasGeminiKey: Boolean = false,
    onRefreshNews: () -> Unit,
    onRequestGeminiSummary: () -> Unit = {},
    onOpenFactCheckWithNews: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val context = LocalContext.current
    val whitelist = remember { runCatching { SourceWhitelistRegistry.loadDefault() }.getOrNull() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .themedSurfaceCard()
            .padding(13.dp)
            .testTag("stock_news_summary_card"),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Newspaper,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(15.dp)
                )
                Column {
                    Text(
                        text = "LATEST NEWS · 3-LINE BRIEF",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = tokens.accentSecondary
                    )
                    Text(
                        text = "최신 뉴스 & 핵심 3줄 요약",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                val successState = newsState as? StockNewsUiState.Success
                val alreadyGemini = successState?.summary?.sourceLabel == "GEMINI AI"
                val isAiBusy = successState?.isSummarizingAi == true
                if (onOpenFactCheckWithNews != null && successState != null && successState.articles.isNotEmpty()) {
                    Surface(
                        onClick = {
                            val compiled = successState.articles.take(5).joinToString("\n") { a ->
                                "${a.title} (${a.publisher})."
                            }
                            onOpenFactCheckWithNews(compiled)
                        },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = tokens.surfaceRecessed,
                        border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                        modifier = Modifier.testTag("fact_check_stock_news_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = "뉴스 팩트체크",
                                tint = tokens.signalUp,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "팩트체크",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.signalUp
                            )
                        }
                    }
                }
                if (hasGeminiKey && successState != null && successState.articles.isNotEmpty() && !alreadyGemini) {
                    Surface(
                        onClick = { if (!isAiBusy) onRequestGeminiSummary() },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = tokens.accent,
                        modifier = Modifier.testTag("request_gemini_news_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Gemini 3줄 요약",
                                tint = tokens.accentInk,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (isAiBusy) "요약 중..." else "AI 3줄 요약",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.accentInk
                            )
                        }
                    }
                }
                Surface(
                    onClick = onRefreshNews,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surfaceRecessed,
                    border = BorderStroke(tokens.borderWidth, tokens.border),
                    modifier = Modifier.testTag("refresh_stock_news_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "뉴스 새로고침",
                            tint = tokens.accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "갱신",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                }
            }
        }

        when {
            newsState is StockNewsUiState.Loading ||
                (newsState is StockNewsUiState.Success && !newsState.symbol.equals(symbol, ignoreCase = true)) -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = tokens.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Yahoo Finance 뉴스 수집 및 3줄 요약 분석 중...",
                        fontSize = 11.sp,
                        color = tokens.textSecondary
                    )
                }
            }

            newsState is StockNewsUiState.Error -> {
                Text(
                    text = newsState.message,
                    fontSize = 11.sp,
                    color = tokens.textSecondary
                )
            }

            newsState is StockNewsUiState.Success -> {
                val summary = newsState.summary
                val toneColor = when (summary.tone) {
                    NewsSentimentTone.BULLISH -> tokens.signalUp
                    NewsSentimentTone.BEARISH -> tokens.signalDown
                    NewsSentimentTone.NEUTRAL -> tokens.signalNeutral
                }
                val toneTint = when (summary.tone) {
                    NewsSentimentTone.BULLISH -> tokens.signalUpTint
                    NewsSentimentTone.BEARISH -> tokens.signalDownTint
                    NewsSentimentTone.NEUTRAL -> tokens.surfaceElevated
                }

                // Tone & Source Badges Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = toneTint,
                        border = BorderStroke(tokens.borderWidth, toneColor.copy(alpha = 0.72f)),
                        modifier = Modifier.testTag("news_sentiment_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(toneColor)
                            )
                            Text(
                                text = "${summary.tone.label} · ${summary.tone.badgeCode}",
                                style = GlacialMicroMono.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                                color = toneColor
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = tokens.surfaceRecessed,
                        border = BorderStroke(tokens.borderWidth, tokens.border)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = tokens.accentSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = summary.sourceLabel,
                                style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                color = tokens.textSecondary
                            )
                        }
                    }
                }

                // 3-Line Summary Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.controlRadius + 2.dp))
                        .background(tokens.surfaceRecessed)
                        .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius + 2.dp))
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    summary.bullets.forEachIndexed { idx, line ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "0${idx + 1}",
                                style = GlacialMicroMono.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                color = toneColor,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                            Text(
                                text = line,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Latest Yahoo Finance Headlines List
                if (newsState.articles.isNotEmpty()) {
                    val dateFmt = SimpleDateFormat("MM/dd HH:mm", Locale.KOREA)
                    HorizontalDivider(color = tokens.border.copy(alpha = 0.55f))
                    Text(
                        text = "YAHOO FINANCE 최신 헤드라인 (${newsState.articles.size})",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                        color = tokens.textMuted
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        newsState.articles.take(5).forEachIndexed { idx, article ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(tokens.controlRadius))
                                    .clickable(enabled = article.link.isNotBlank()) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(article.link))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = article.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 15.sp
                                    )
                                    val timeStr = if (article.publishedAtMillis > 0L) {
                                        " · ${dateFmt.format(Date(article.publishedAtMillis))}"
                                    } else ""
                                    val srcCls = whitelist?.classifyUrlOrPublisher(article.link, article.publisher)
                                    val tierTag = when {
                                        srcCls?.tier == SourceTier.TIER_1 -> "TIER 1"
                                        srcCls?.tier == SourceTier.TIER_2 -> "TIER 2"
                                        srcCls?.isStateMedia == true -> "관영매체"
                                        srcCls?.matchedSourceName != null && srcCls.isExcluded -> "주의·비공식"
                                        else -> "일반 매체"
                                    }
                                    val tierColor = when {
                                        srcCls?.tier == SourceTier.TIER_1 -> tokens.signalUp
                                        srcCls?.tier == SourceTier.TIER_2 -> tokens.accentSecondary
                                        srcCls?.isStateMedia == true || (srcCls?.matchedSourceName != null && srcCls.isExcluded) -> tokens.signalDown
                                        else -> tokens.textMuted
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(tokens.controlRadius),
                                            color = tokens.surfaceRecessed,
                                            border = BorderStroke(tokens.borderWidth, tierColor.copy(alpha = 0.65f))
                                        ) {
                                            Text(
                                                text = tierTag,
                                                style = GlacialMicroMono.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                                                color = tierColor,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = "${article.publisher}$timeStr",
                                            fontSize = 9.5.sp,
                                            color = tokens.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (article.link.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "원문 보기",
                                        tint = tokens.textMuted,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(13.dp)
                                    )
                                }
                            }
                            if (idx < newsState.articles.take(5).lastIndex) {
                                HorizontalDivider(color = tokens.border.copy(alpha = 0.3f))
                            }
                        }
                    }
                }
            }

            else -> {
                Text(
                    text = "새로고침을 눌러 최신 뉴스와 AI 3줄 요약을 불러오세요.",
                    fontSize = 11.sp,
                    color = tokens.textMuted
                )
            }
        }
    }
}
