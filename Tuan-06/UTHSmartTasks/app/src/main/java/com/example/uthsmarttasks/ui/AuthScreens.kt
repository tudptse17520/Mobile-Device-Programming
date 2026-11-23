package com.example.uthsmarttasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uthsmarttasks.R
import com.example.uthsmarttasks.BuildConfig

@Composable
internal fun StartScreen(onContinue: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Blue).clickable(onClick = onContinue).padding(start = 28.dp, end = 28.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val shape = RoundedCornerShape(27.dp)
            Icon(painterResource(R.drawable.ic_figma_start_logo), null, tint = Color.Unspecified,
                modifier = Modifier.size(116.dp).shadow(14.dp, shape).background(Color.White, shape))
            Spacer(Modifier.height(22.dp))
            Text(buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("UTH") }
                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(" Todo") }
            }, color = Color.White, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-1).sp)
            Spacer(Modifier.height(8.dp))
            Text("Việc học, việc nhà — gọn gàng mỗi ngày", color = Color.White.copy(alpha = .9f), fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        Box(Modifier.width(120.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .28f))) {
            Box(Modifier.align(Alignment.CenterStart).width(48.dp).fillMaxHeight().clip(CircleShape).background(Color.White))
        }
        Text("Phiên bản ${BuildConfig.VERSION_NAME}", color = Color.White.copy(alpha = .9f), fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
    }
}

@Composable
private fun BrandHeader(onSkip: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Blue),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_figma_onboarding_logo), null, tint = Color.Unspecified, modifier = Modifier.size(32.dp))
        }
        Text("UTH", modifier = Modifier.padding(start = 10.dp), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF1C1C1E))
        Text(" Todo", color = Blue, fontWeight = FontWeight.Medium, fontSize = 18.sp)
        Spacer(Modifier.weight(1f))
        Box(Modifier.height(32.dp).clickable(onClick = onSkip), contentAlignment = Alignment.CenterEnd) {
            Text("Bỏ qua", color = Color(0xFF6B6B70), fontSize = 14.sp)
        }
    }
}

@Composable
internal fun OnboardingScreen(onContinue: () -> Unit, onSkip: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val titles = listOf("Mọi việc, gọn trong một chỗ", "Chia theo Học tập và Cuộc sống", "Nhắc đúng lúc")
    val descriptions = listOf(
        "Ghi lại bài tập, việc nhà, lịch hẹn. Không còn quên việc nào.",
        "Mỗi việc có nhóm riêng, nhìn là biết hôm nay cần lo gì.",
        "Bật thông báo để UTH Todo nhắc bạn trước hạn chót."
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
      val minHeight = maxHeight.coerceAtLeast(720.dp)
      Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = minHeight)
            .padding(start = 28.dp, end = 28.dp, top = topAfterStatusBar(60.dp), bottom = 16.dp)
      ) {
        BrandHeader(onSkip)
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            OnboardingIllustration(step)
        }
        Column(Modifier.heightIn(min = 150.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titles[step], color = Color(0xFF1C1C1E), fontSize = 28.sp, lineHeight = 36.sp,
                letterSpacing = (-0.4).sp, fontWeight = FontWeight.Bold)
            Text(descriptions[step], color = Color(0xFF5C5C62), fontSize = 16.sp, lineHeight = 24.sp)
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { index ->
                Box(
                    Modifier.width(if (index == step) 24.dp else 8.dp).height(8.dp)
                        .clip(CircleShape)
                        .background(if (index == step) Blue else Color(0xFFD1D1D6))
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = { if (step < 2) step++ else onContinue() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Blue),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(if (step == 2) "Bắt đầu ngay" else "Tiếp tục", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }
}

@Composable
private fun OnboardingIllustration(step: Int, modifier: Modifier = Modifier) {
    val illustrationBlue = Color(0xFFEAF0FD)
    Box(
        Modifier.then(modifier).size(width = 220.dp, height = 260.dp)
            .clip(RoundedCornerShape(28.dp)).background(illustrationBlue),
        contentAlignment = Alignment.Center
    ) {
        when (step) {
            0 -> Column(
                Modifier.width(200.dp).offset(y = 7.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(3) { index ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (index == 0) {
                                Box(Modifier.size(22.dp).clip(CircleShape).background(Blue), contentAlignment = Alignment.Center) {
                                    Icon(painterResource(R.drawable.ic_figma_subtask_check), null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            } else {
                                Box(Modifier.size(22.dp).border(2.dp, Color(0xFFC7C7CC), CircleShape))
                            }
                            Spacer(Modifier.width(12.dp))
                            Box(
                                Modifier.width(listOf(110.dp, 90.dp, 120.dp)[index]).height(8.dp)
                                    .clip(CircleShape).background(Color(0xFFE4E4EA))
                            )
                        }
                    }
                }
            }
            1 -> Column(
                Modifier.width(200.dp).offset(y = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                listOf("Học tập" to PaleBlue, "Cuộc sống" to Color(0xFFFFE9D9)).forEach { (label, color) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(71.dp),
                        shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 3.dp
                    ) {
                        Column(Modifier.padding(start = 16.dp, top = 16.dp)) {
                            Text(
                                label,
                                Modifier.clip(RoundedCornerShape(8.dp)).background(color)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                color = if (label == "Học tập") Blue else Color(0xFFD64200),
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(8.dp))
                            Box(Modifier.width(if (label == "Học tập") 140.dp else 110.dp).height(8.dp).clip(CircleShape).background(Color(0xFFE4E4EA)))
                        }
                    }
                }
            }
            else -> Column(Modifier.width(180.dp).offset(y = 11.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(84.dp), shape = CircleShape, color = Color.White,
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_figma_onboarding_bell), null, tint = Blue, modifier = Modifier.size(40.dp))
                    }
                }
                Spacer(Modifier.height(18.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp), color = Color.White, shadowElevation = 4.dp
                ) {
                    Text("Ôn bài Toán lúc 19:00", Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), color = Color(0xFF1C1C1E), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
internal fun LoginScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onGuest: () -> Unit,
    loading: Boolean,
    errorMessage: String?
) {
    val textColor = Color(0xFF1C1C1E)
    val subtle = Color(0xFF6B6B70)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        val minHeight = maxHeight.coerceAtLeast(690.dp)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = minHeight)
                .padding(start = 28.dp, end = 28.dp, top = topAfterStatusBar(60.dp), bottom = 16.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-10).dp).size(44.dp)) {
                Icon(painterResource(R.drawable.ic_figma_back), "Quay lại", tint = textColor, modifier = Modifier.size(24.dp))
            }
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically)
            ) {
                val shape = RoundedCornerShape(26.dp)
                Icon(painterResource(R.drawable.ic_figma_login_logo), null, tint = Color.Unspecified,
                    modifier = Modifier.size(88.dp).shadow(12.dp, shape, ambientColor = Blue, spotColor = Blue).background(Blue, shape))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Chào mừng đến với\nUTH Todo", color = textColor, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp, fontWeight = FontWeight.Bold)
                    Text("Đăng nhập để lưu công việc và đồng bộ trên mọi thiết bị của bạn.", color = Color(0xFF5C5C62), fontSize = 16.sp, lineHeight = 24.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BenefitRow(R.drawable.ic_figma_sync, "Tự động sao lưu, không lo mất dữ liệu")
                    BenefitRow(R.drawable.ic_figma_phone, "Dùng trên iPhone, iPad và Mac")
                }
            }
            OutlinedButton(
                onClick = onContinue, enabled = !loading, modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDADCE0)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor), contentPadding = PaddingValues(0.dp)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(26.dp).border(1.dp, Color(0xFFC7C7CC), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Text("G", color = Color(0xFF5C5C62), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("Tiếp tục với Google", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                }
            }
            errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = Color(0xFFE5E5EA))
                Text("hoặc", Modifier.padding(horizontal = 12.dp), color = subtle, fontSize = 13.sp, lineHeight = 17.sp)
                HorizontalDivider(Modifier.weight(1f), color = Color(0xFFE5E5EA))
            }
            TextButton(onClick = onGuest, modifier = Modifier.fillMaxWidth().height(48.dp), contentPadding = PaddingValues(0.dp)) {
                Text("Dùng thử không cần tài khoản", color = Blue, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
            Text(buildAnnotatedString {
                val link = SpanStyle(color = Color(0xFF3A3A3C), textDecoration = TextDecoration.Underline)
                append("Khi tiếp tục, bạn đồng ý với ")
                withStyle(link) { append("Điều khoản sử dụng") }
                append(" và ")
                withStyle(link) { append("Chính sách quyền riêng tư") }
                append(" của UTH Todo.")
            }, Modifier.fillMaxWidth().padding(top = 20.dp), color = subtle, fontSize = 12.sp,
                lineHeight = 18.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun BenefitRow(iconRes: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(iconRes), null, tint = Blue, modifier = Modifier.size(18.dp))
        Text(text, Modifier.padding(start = 10.dp), color = Color(0xFF3A3A3C), fontSize = 14.sp)
    }
}
