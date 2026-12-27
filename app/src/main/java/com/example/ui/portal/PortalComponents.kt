package com.example.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.appBodyFont

/**
 * Vector Luck Six crest logo: Golden crown + white die with navy pips inside golden ring.
 */
@Composable
fun LuckSixCrestLogo(
    horizontal: Boolean = false,
    subtitle: String = "Play • Win • Enjoy",
    iconSize: Dp = 44.dp
) {
    val emblem: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(iconSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(iconSize)) {
                val w = size.width
                val h = size.height
                // Outer golden laurel arc
                drawArc(
                    color = PortalColors.Golden,
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(w * 0.06f, h * 0.14f),
                    size = Size(w * 0.88f, h * 0.82f),
                    style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
                )
                // Dark navy disc backing
                drawCircle(
                    color = PortalColors.NavyDark,
                    radius = w * 0.36f,
                    center = Offset(w * 0.5f, h * 0.55f)
                )
                // Golden crown above die
                val crown = Path().apply {
                    moveTo(w * 0.28f, h * 0.29f)
                    lineTo(w * 0.24f, h * 0.11f)
                    lineTo(w * 0.40f, h * 0.21f)
                    lineTo(w * 0.50f, h * 0.06f)
                    lineTo(w * 0.60f, h * 0.21f)
                    lineTo(w * 0.76f, h * 0.11f)
                    lineTo(w * 0.72f, h * 0.29f)
                    close()
                }
                drawPath(crown, color = PortalColors.Golden)
                // Crisp white rounded die
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.31f, h * 0.35f),
                    size = Size(w * 0.38f, h * 0.38f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                // Die pips (Luck Six!)
                val pipR = w * 0.036f
                val pipColor = PortalColors.DeepNavy
                listOf(
                    Offset(0.41f, 0.44f), Offset(0.59f, 0.44f),
                    Offset(0.41f, 0.54f), Offset(0.59f, 0.54f),
                    Offset(0.41f, 0.64f), Offset(0.59f, 0.64f)
                ).forEach { pt ->
                    drawCircle(color = pipColor, radius = pipR, center = Offset(w * pt.x, h * pt.y))
                }
            }
        }
    }

    if (horizontal) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            emblem()
            Column {
                Text(
                    text = "Luck Six",
                    color = PortalColors.Golden,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    color = PortalColors.TextOnNavyMuted,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            emblem()
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Luck Six",
                color = PortalColors.Golden,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = PortalColors.TextOnNavyMuted,
                fontSize = 10.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PortalCard(
    modifier: Modifier = Modifier,
    padding: Dp = 14.dp,
    borderColor: Color = PortalColors.BorderLight,
    backgroundColor: Color = PortalColors.SurfaceWhite,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = PortalColors.DeepNavy.copy(alpha = 0.08f),
                spotColor = PortalColors.DeepNavy.copy(alpha = 0.08f)
            ),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            content = content
        )
    }
}

@Composable
fun GradientKpiCard(
    title: String,
    value: String,
    deltaText: String,
    icon: ImageVector,
    gradient: Brush,
    positiveDelta: Boolean = true,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(16.dp), spotColor = PortalColors.DeepNavy.copy(alpha = 0.14f))
            .clip(RoundedCornerShape(16.dp))
            .background(gradient)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = value,
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title,
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(
                        imageVector = if (positiveDelta) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = deltaText,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = PortalColors.DeepNavy,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PastelKpiCard(
    title: String,
    value: String,
    deltaText: String,
    icon: ImageVector,
    iconBg: Color,
    cardGradient: Brush,
    positiveDelta: Boolean = true,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = PortalColors.DeepNavy.copy(alpha = 0.06f))
            .clip(RoundedCornerShape(16.dp))
            .background(cardGradient)
            .border(1.dp, iconBg.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    color = PortalColors.DeepNavy,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    color = PortalColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${if (positiveDelta) "↑" else "↓"} $deltaText",
                        color = if (positiveDelta) PortalColors.Emerald else PortalColors.Rose,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = iconBg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status.lowercase()) {
        "active", "success", "approved", "verified", "completed", "routed", "immutable" ->
            PortalColors.EmeraldSoft to PortalColors.Emerald
        "pending", "warning", "medium" ->
            PortalColors.OrangeSoft to PortalColors.Orange
        "suspended", "rejected", "banned", "high", "failed" ->
            PortalColors.RoseSoft to PortalColors.Rose
        "info", "low" ->
            PortalColors.BlueSoft to PortalColors.RoyalBlue
        else ->
            PortalColors.PurpleSoft to PortalColors.Purple
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun PortalSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(PortalColors.SurfaceWhite)
            .border(1.dp, PortalColors.BorderLight, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = PortalColors.TextMuted,
            modifier = Modifier.size(20.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(text = placeholder, color = PortalColors.TextMuted, fontSize = 13.sp, maxLines = 1)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = PortalColors.TextPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(PortalColors.RoyalBlue),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = PortalColors.TextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun PortalFilterRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSel = option == selected
            Surface(
                onClick = { onSelect(option) },
                shape = RoundedCornerShape(50),
                color = if (isSel) PortalColors.RoyalBlue else PortalColors.SurfaceWhite,
                border = BorderStroke(1.dp, if (isSel) PortalColors.RoyalBlue else PortalColors.BorderLight),
                modifier = Modifier.height(48.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        color = if (isSel) Color.White else PortalColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    totalItems: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalPages.coerceAtLeast(1)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Page ${currentPage + 1} of $safeTotal • $totalItems items",
            color = PortalColors.TextMuted,
            fontSize = 11.5.sp,
            fontFamily = JetBrainsMonoFontFamily
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = { if (currentPage > 0) onPageChange(currentPage - 1) },
                enabled = currentPage > 0
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous page",
                    tint = if (currentPage > 0) PortalColors.DeepNavy else PortalColors.BorderStrong
                )
            }
            Text(
                text = "${currentPage + 1}",
                color = PortalColors.RoyalBlue,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                fontFamily = JetBrainsMonoFontFamily
            )
            IconButton(
                onClick = { if (currentPage < safeTotal - 1) onPageChange(currentPage + 1) },
                enabled = currentPage < safeTotal - 1
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next page",
                    tint = if (currentPage < safeTotal - 1) PortalColors.DeepNavy else PortalColors.BorderStrong
                )
            }
        }
    }
}

@Composable
fun NotificationBellButton(
    count: Int,
    onDark: Boolean,
    onClick: () -> Unit,
    testTag: String = "portal_notifications_btn"
) {
    Box(modifier = Modifier.testTag(testTag)) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Rounded.Notifications,
                contentDescription = "Notifications",
                tint = if (onDark) Color.White else PortalColors.DeepNavy,
                modifier = Modifier.size(23.dp)
            )
        }
        if (count > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(PortalColors.Rose),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (count > 9) "9+" else "$count",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ApprovalConfirmModal(
    item: ApprovalItem,
    isBn: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = PortalColors.Emerald,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = if (isBn) "অনুমোদন নিশ্চিত করুন" else "Confirm Approval",
                color = PortalColors.DeepNavy,
                fontFamily = appBodyFont(isBn),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Are you sure you want to approve this request?",
                    color = PortalColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                HorizontalDivider(color = PortalColors.BorderLight)
                DetailPair("Request ID", item.id)
                DetailPair("User", "${item.userName} (${item.userId})")
                if (item.amount != null) {
                    DetailPair("Amount", formatTaka(item.amount))
                }
                if (item.method != "—") {
                    DetailPair("Method", item.method)
                }
                if (item.transactionId.isNotBlank()) {
                    DetailPair("TrxID", item.transactionId)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Emerald, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isBn) "হ্যাঁ, অনুমোদন করুন" else "Approve Request", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PortalColors.BorderStrong),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isBn) "বাতিল" else "Cancel", color = PortalColors.TextSecondary)
            }
        }
    )
}

@Composable
fun RejectConfirmModal(
    item: ApprovalItem,
    isBn: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        icon = {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = PortalColors.Rose, modifier = Modifier.size(32.dp))
        },
        title = {
            Text(
                text = if (isBn) "রিকোয়েস্ট বাতিল করবেন?" else "Reject Request?",
                color = PortalColors.DeepNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Reject ${item.id} for ${item.userName}?",
                    color = PortalColors.TextSecondary,
                    fontSize = 13.5.sp
                )
                if (item.amount != null) {
                    DetailPair("Amount", formatTaka(item.amount))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Rose, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isBn) "বাতিল করুন" else "Reject", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(if (isBn) "ফিরে যান" else "Cancel", color = PortalColors.TextSecondary)
            }
        }
    )
}

@Composable
fun NotificationCenterDialog(
    title: String,
    notifications: List<PortalNotification>,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                TextButton(onClick = onMarkAllRead) {
                    Text("Mark all read", color = PortalColors.RoyalBlue, fontSize = 12.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (notifications.isEmpty()) {
                    Text("No notifications right now.", color = PortalColors.TextMuted, fontSize = 13.sp)
                } else {
                    notifications.forEach { n ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (n.unread) PortalColors.BlueSoft else PortalColors.SurfaceMuted,
                            border = BorderStroke(1.dp, PortalColors.BorderLight)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(n.title, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text(n.time, color = PortalColors.TextMuted, fontSize = 10.sp)
                                }
                                Text(n.message, color = PortalColors.TextSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
fun DetailPair(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = PortalColors.TextMuted, fontSize = 12.sp)
        Text(
            text = value,
            color = PortalColors.DeepNavy,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    icon: ImageVector,
    iconTint: Color = PortalColors.RoyalBlue,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                color = PortalColors.DeepNavy,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text(
                    text = actionLabel,
                    color = PortalColors.RoyalBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}
