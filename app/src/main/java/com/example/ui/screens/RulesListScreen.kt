package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlertRule
import com.example.model.RuleScope
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayIconSphere
import com.example.ui.components.ClayPillButton
import com.example.ui.components.clayPill
import com.example.ui.components.clayRecessed
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayButter
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayLavender
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RulesListScreen(
    rules: List<AlertRule>,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onAddNewRule: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        containerColor = ClayCanvas,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddNewRule,
                containerColor = BrandPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("fab_add_rule")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "규칙 추가",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ClayCanvas)
                .padding(innerPadding)
                .padding(16.dp)
                .testTag("rules_list_screen")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "온디바이스 감시 규칙 관리",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "등록된 ${rules.size}개의 온디바이스 알림 규칙",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                val activeCount = rules.count { it.isEnabled }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ClaySky,
                    modifier = Modifier.clayPill(color = ClaySky, cornerRadius = 14.dp, elevation = 3.dp)
                ) {
                    Text(
                        text = "${activeCount}개 활성",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = BrandPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (rules.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ClayCard(
                        cornerRadius = 26.dp,
                        baseColor = ClaySurfaceBright,
                        elevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ClayIconSphere(color = BrandPrimary, size = 56.dp) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text("등록된 알림 규칙이 없습니다.", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("골든크로스, 목표가 돌파, 엘리엇 파동 조건을 만들어보세요.", fontSize = 12.sp, color = TextSecondary)
                            Spacer(modifier = Modifier.height(16.dp))
                            ClayPillButton(
                                onClick = onAddNewRule,
                                containerColor = BrandPrimary,
                                contentColor = Color.White,
                                cornerRadius = 18.dp,
                                modifier = Modifier.testTag("empty_add_rule_btn")
                            ) {
                                Text("첫 번째 조건 알림 생성", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(rules, key = { it.id }) { rule ->
                        val (scopeBg, scopeFg) = when (rule.scope) {
                            RuleScope.SPECIFIC -> ClaySky to BrandPrimary
                            RuleScope.ALL_KOSPI -> ClaySky to NeonCyan
                            RuleScope.ALL_KOSDAQ -> ClayMint to NeonGreen
                            RuleScope.ALL_US -> ClayLavender to NeonPurple
                            RuleScope.ALL_CRYPTO -> ClayButter to NeonAmber
                            RuleScope.FAVORITES -> ClayButter to NeonAmber
                        }

                        ClayCard(
                            modifier = Modifier.fillMaxWidth().testTag("rule_card_${rule.id}"),
                            cornerRadius = 22.dp,
                            baseColor = ClaySurface,
                            elevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = scopeBg) {
                                        Text(
                                            text = if (rule.scope == RuleScope.SPECIFIC && rule.targetSymbolName.isNotBlank()) rule.targetSymbolName else rule.scope.displayName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scopeFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = rule.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = TextPrimary
                                    )
                                }

                                Switch(
                                    checked = rule.isEnabled,
                                    onCheckedChange = { onToggleRule(rule.id, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = BrandPrimary,
                                        uncheckedThumbColor = TextMuted,
                                        uncheckedTrackColor = ClaySurfaceRecessed
                                    ),
                                    modifier = Modifier.testTag("rule_manage_switch_${rule.id}")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayRecessed(cornerRadius = 14.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.7f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "조건: ${rule.formattedSummary()}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NeonGreen
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "주기: ${rule.timeframe.label} | 쿨다운: ${rule.cooldownMinutes}분",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteRule(rule.id) },
                                    modifier = Modifier.size(32.dp).testTag("delete_rule_manage_btn_${rule.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "삭제",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (rule.lastTriggeredAt > 0) {
                                val dateStr = SimpleDateFormat("MM/dd HH:mm", Locale.KOREA).format(Date(rule.lastTriggeredAt))
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Filled.AlarmOn, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("최근 발동: $dateStr", fontSize = 10.sp, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
