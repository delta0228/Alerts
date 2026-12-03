package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayIconSphere
import com.example.ui.components.ClayPillButton
import com.example.ui.components.SystemArchitectureDiagramCanvas
import com.example.ui.components.clayRecessed
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayButter
import com.example.ui.theme.ClayLavender
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ArchitectureDocsDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        ClayCard(
            cornerRadius = 28.dp,
            baseColor = ClaySurface,
            elevation = 12.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .testTag("architecture_docs_dialog")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClayIconSphere(color = BrandPrimary, size = 36.dp) {
                        Icon(
                            imageVector = Icons.Filled.AccountTree,
                            contentDescription = "Architecture",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "시스템 아키텍처 & 설계 명세",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clayRecessed(cornerRadius = 17.dp, baseColor = ClaySurfaceRecessed)
                        .testTag("close_docs_dialog_btn")
                ) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = "닫기", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = ClayBorder)

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Drawing UX: Visual Node & Pipeline Diagram replacing verbose bullet walls
                Text(
                    text = "온디바이스 데이터 & 엔진 파이프라인",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimary
                )
                SystemArchitectureDiagramCanvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                )

                DocSectionCard(
                    icon = Icons.Filled.Dns,
                    iconTint = BrandPrimary,
                    badgeBg = ClaySky,
                    title = "1. 핵심 스택 (Claymorphism + Compose)"
                ) {
                    Text(
                        text = "• UI: Kotlin + Jetpack Compose (M3) + Canvas Drawing UX\n" +
                                "• 로컬 DB: Room (AlertRule, AlertHistory, StockCache)\n" +
                                "• 비동기: Coroutines & StateFlow 실시간 틱 평가",
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = TextSecondary
                    )
                }

                DocSectionCard(
                    icon = Icons.Filled.Storage,
                    iconTint = NeonAmber,
                    badgeBg = ClayButter,
                    title = "2. 핵심 데이터 모델 요약"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SchemaPill(title = "alert_rules", desc = "종목·주기·임계값·쿨다운", modifier = Modifier.weight(1f))
                        SchemaPill(title = "alert_histories", desc = "발동가·등락률·읽음상태", modifier = Modifier.weight(1f))
                    }
                }

                DocSectionCard(
                    icon = Icons.Filled.Code,
                    iconTint = NeonGreen,
                    badgeBg = ClayMint,
                    title = "3. 온디바이스 지표 & 파동 엔진"
                ) {
                    Text(
                        text = "• 엘리엇 파동: Zigzag 극점 + 3대 불가변 원칙 + 피보나치 검증\n" +
                                "• 보조지표: MA(5/20/60/120), RSI(14), 볼린저밴드, MACD\n" +
                                "• 쿨다운: 중복 발동 자동 억제 엔진 내장",
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = TextSecondary
                    )
                }

                DocSectionCard(
                    icon = Icons.Filled.Schedule,
                    iconTint = NeonPurple,
                    badgeBg = ClayLavender,
                    title = "4. 확장 아키텍처 로드맵"
                ) {
                    Text(
                        text = "실시간 OpenAPI WebSocket → 타임시리즈 캔들 집계 → 전략 백테스트 & 푸시 알림 연동",
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ClayPillButton(
                onClick = onDismiss,
                containerColor = BrandPrimary,
                contentColor = Color.White,
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth().testTag("confirm_docs_btn")
            ) {
                Text("확인 및 닫기", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun DocSectionCard(
    icon: ImageVector,
    iconTint: Color,
    badgeBg: Color,
    title: String,
    content: @Composable () -> Unit
) {
    ClayCard(
        cornerRadius = 18.dp,
        baseColor = ClaySurfaceBright,
        elevation = 4.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.padding(6.dp).size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun SchemaPill(title: String, desc: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clayRecessed(cornerRadius = 12.dp, baseColor = ClaySurfaceRecessed)
            .padding(10.dp)
    ) {
        Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = desc, fontSize = 10.sp, color = TextSecondary)
    }
}
