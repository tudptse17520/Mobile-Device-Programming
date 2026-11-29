package com.example.uthsmarttasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

@Composable
internal fun SkeletonBlock(modifier: Modifier, shape: Shape = RoundedCornerShape(6.dp)) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant, shape))
}

@Composable
internal fun TaskRowsSkeleton(modifier: Modifier = Modifier, count: Int = 4) {
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "Đang tải dữ liệu" },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) { index ->
            Row(
                Modifier.fillMaxWidth().height(66.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBlock(Modifier.size(26.dp), CircleShape)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(if (index % 2 == 0) .75f else .6f).height(14.dp))
                    SkeletonBlock(Modifier.width(88.dp).height(10.dp))
                }
            }
        }
    }
}

@Composable
internal fun HomeSummarySkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(
            Modifier.fillMaxWidth().height(121.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp))
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(Modifier.width(116.dp).height(12.dp))
                SkeletonBlock(Modifier.width(95.dp).height(23.dp))
                SkeletonBlock(Modifier.fillMaxWidth(.9f).height(12.dp))
            }
            SkeletonBlock(Modifier.size(72.dp), CircleShape)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                Column(
                    Modifier.weight(1f).height(123.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SkeletonBlock(Modifier.size(36.dp), RoundedCornerShape(10.dp))
                    SkeletonBlock(Modifier.width(76.dp).height(14.dp))
                    SkeletonBlock(Modifier.width(92.dp).height(10.dp))
                }
            }
        }
    }
}
