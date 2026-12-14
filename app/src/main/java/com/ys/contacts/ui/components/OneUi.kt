package com.ys.contacts.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.ys.contacts.data.rememberContactPhoto
import com.ys.contacts.ui.theme.LocalYsColors

/** One UI's page colour, drawn edge to edge under the status bar. */
@Composable
fun YsPage(
    modifier: Modifier = Modifier,
    color: Color = LocalYsColors.current.page,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.background(color), content = content)
}

/** The 44dp circular icon button One UI puts in every header. */
@Composable
fun YsIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = LocalYsColors.current.ink,
    background: Color = Color.Transparent,
    size: Dp = 44.dp,
    iconSize: Dp = 23.dp,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(stiffness = 800f, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "iconPress",
    )
    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = size / 2),
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Screen title: 30sp bold, left aligned, the way One UI does it. */
@Composable
fun YsScreenTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalYsColors.current.ink,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.displayMedium,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * A One UI surface: 24dp corners, no border, and a spring press instead of
 * Material's elevation tint. Tap and long-press share one gesture detector so
 * selection never competes with the click.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun YsCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    color: Color = LocalYsColors.current.card,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.984f else 1f,
        animationSpec = spring(stiffness = 900f, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardPress",
    )
    var m = modifier
        .scale(scale)
        .clip(shape)
        .background(color)
    if (border != null) m = m.border(border, shape)
    if (onClick != null || onLongClick != null) {
        m = m.combinedClickable(
            interactionSource = interaction,
            indication = ripple(),
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
    }
    Column(modifier = m.padding(contentPadding), content = content)
}

/** Grouped settings card with an optional caption above it. */
@Composable
fun YsGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalYsColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = c.inkMuted,
                modifier = Modifier.padding(start = 34.dp, top = 20.dp, bottom = 8.dp),
            )
        }
        YsCard(modifier = Modifier.padding(horizontal = 16.dp), content = content)
    }
}

@Composable
fun YsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color? = null,
    trailing: @Composable (() -> Unit)? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    titleColor: Color = LocalYsColors.current.ink,
) {
    val c = LocalYsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClick = onClick,
                    )
                } else Modifier
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background((leadingTint ?: c.accent).copy(alpha = if (c.isDark) 0.18f else 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = leadingTint ?: c.accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(15.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = YsIcons.ChevronRight,
                contentDescription = null,
                tint = c.inkFaint,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
fun YsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
) {
    YsRow(
        title = title,
        subtitle = subtitle,
        leadingIcon = leadingIcon,
        modifier = modifier,
        onClick = { onCheckedChange(!checked) },
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = LocalYsColors.current.accent,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = LocalYsColors.current.inkFaint,
                    uncheckedTrackColor = LocalYsColors.current.wellStrong,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        },
    )
}

@Composable
fun YsHairline(modifier: Modifier = Modifier, startInset: Dp = 20.dp) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startInset, end = 20.dp)
            .height(1.dp)
            .background(LocalYsColors.current.hairline),
    )
}

@Composable
fun YsPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = LocalYsColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "btn")
    Row(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(if (enabled) c.accent else c.wellStrong)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) c.onAccent else c.inkFaint,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(9.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) c.onAccent else c.inkFaint,
        )
    }
}

@Composable
fun YsSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = LocalYsColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "btn2")
    Row(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(c.well)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = c.ink, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, color = c.ink)
    }
}

@Composable
fun YsChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accent: Color? = null,
    leadingDot: Color? = null,
    leadingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalYsColors.current
    val tint = accent ?: c.accent
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) tint else c.well)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = null,
                    indication = ripple(bounded = false),
                    onClick = onClick,
                ) else Modifier
            )
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingDot != null) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(leadingDot))
            Spacer(Modifier.width(7.dp))
        }
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) c.onAccent else c.inkMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) c.onAccent else c.ink,
            maxLines = 1,
        )
    }
}

@Composable
fun YsBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = LocalYsColors.current.accent,
    size: Dp = 52.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.36f))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val c = LocalYsColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        YsBadge(icon = icon, size = 62.dp)
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            action()
        }
    }
}

/** The pill switcher One UI uses for two or three exclusive views. */
@Composable
fun SegmentedPill(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalYsColors.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(c.well)
            .padding(3.dp),
    ) {
        items.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (selected) c.card else Color.Transparent)
                    .clickable(interactionSource = null, indication = ripple(bounded = false)) {
                        onSelect(index)
                    }
                    .padding(vertical = 9.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) c.ink else c.inkMuted,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ------------------------------------------------------------------ avatars

private val AvatarPalette = listOf(
    Color(0xFF5B8DEF), Color(0xFF39A88B), Color(0xFFE0803A), Color(0xFF9B6BE8),
    Color(0xFFD65C86), Color(0xFF3E9BC4), Color(0xFFB07A3F), Color(0xFF6C7BD9),
    Color(0xFF4CA36B), Color(0xFFD46A5A), Color(0xFF8A6FC2), Color(0xFF2F9D9A),
)

fun avatarColor(seed: String): Color {
    val hash = seed.fold(17) { acc, ch -> acc * 31 + ch.code }
    return AvatarPalette[Math.floorMod(hash, AvatarPalette.size)]
}

/**
 * Contact avatar: the provider photo when there is one, otherwise the initial
 * on a stable colour. The same seed always gets the same colour, so a person
 * is recognisable before the name is read.
 */
@Composable
fun ContactAvatar(
    name: String,
    photoUri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    isGroup: Boolean = false,
    seed: String = name,
    photoOverride: ImageBitmap? = null,
) {
    val c = LocalYsColors.current
    val loaded: ImageBitmap? = rememberContactPhoto(if (photoOverride == null) photoUri else null)
    val photo: ImageBitmap? = photoOverride ?: loaded
    val trimmed = name.trim()
    val initial = trimmed.firstOrNull()
    val isLetter = initial != null && initial.isLetter()
    val background = if (isGroup) c.accentSoft else avatarColor(seed.ifBlank { name })

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (photo != null) c.well else background),
        contentAlignment = Alignment.Center,
    ) {
        when {
            photo != null -> Image(
                bitmap = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
            )
            isGroup -> Icon(
                imageVector = YsIcons.Group,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(size * 0.5f),
            )
            isLetter -> Text(
                text = initial.uppercase(),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.38f).sp,
            )
            else -> Icon(
                imageVector = YsIcons.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.48f),
            )
        }
    }
}

// ------------------------------------------------------------- fields & sheets

/** A rounded search field, recessed into the page. */
@Composable
fun YsSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search contacts",
    onClear: () -> Unit = { onValueChange("") },
    autoFocus: Boolean = false,
) {
    val c = LocalYsColors.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(c.well)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(YsIcons.Search, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        BasicInput(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            modifier = Modifier.weight(1f),
            autoFocus = autoFocus,
            imeAction = androidx.compose.ui.text.input.ImeAction.Search,
        )
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(c.inkFaint.copy(alpha = 0.35f))
                    .clickable(interactionSource = null, indication = ripple(bounded = false), onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(YsIcons.Close, contentDescription = "Clear", tint = c.card, modifier = Modifier.size(11.dp))
            }
        }
    }
}

/** A filled form field: caption above, recessed well, optional error line. */
@Composable
fun YsTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    keyboardType: KeyboardType = KeyboardType.Text,
    leadingIcon: ImageVector? = null,
    error: String? = null,
) {
    val c = LocalYsColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (error != null) c.danger else c.inkMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.well)
                .padding(horizontal = 14.dp, vertical = if (singleLine) 13.dp else 12.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(19.dp).padding(top = 2.dp))
                Spacer(Modifier.width(10.dp))
            }
            BasicInput(
                value = value,
                onValueChange = onValueChange,
                placeholder = placeholder,
                modifier = Modifier.weight(1f),
                singleLine = singleLine,
                maxLines = maxLines,
                keyboardType = keyboardType,
                textStyle = MaterialTheme.typography.bodyLarge,
            )
        }
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = c.danger,
                modifier = Modifier.padding(start = 4.dp, top = 5.dp),
            )
        }
    }
}

/** A well-shaped selector: current value on the left, chevron on the right. */
@Composable
fun YsSelectField(
    label: String?,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Choose",
    leadingIcon: ImageVector? = null,
) {
    val c = LocalYsColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = c.inkMuted,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.well)
                .clickable(interactionSource = null, indication = ripple(), onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = value.ifBlank { placeholder },
                style = MaterialTheme.typography.bodyLarge,
                color = if (value.isBlank()) c.inkFaint else c.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(YsIcons.ChevronDown, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(18.dp))
        }
    }
}

/** A bottom sheet capped at 90% of the window. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YsSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalYsColors.current
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.9f).dp
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
        contentColor = c.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(c.wellStrong))
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState()),
        ) { content() }
    }
}

data class SheetAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
fun YsActionSheet(
    title: String? = null,
    subtitle: String? = null,
    actions: List<SheetAction>,
    onDismiss: () -> Unit,
) {
    val c = LocalYsColors.current
    YsSheet(onDismiss = onDismiss) {
        if (title != null) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 10.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        actions.forEach { action ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = null,
                        indication = ripple(),
                        enabled = action.enabled,
                    ) {
                        onDismiss()
                        action.onClick()
                    }
                    .padding(horizontal = 24.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = when {
                        !action.enabled -> c.inkFaint.copy(alpha = 0.45f)
                        action.destructive -> c.danger
                        else -> c.inkMuted
                    },
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(18.dp))
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        !action.enabled -> c.inkFaint.copy(alpha = 0.6f)
                        action.destructive -> c.danger
                        else -> c.ink
                    },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalYsColors.current.inkMuted,
        modifier = modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp),
    )
}

/** Overflow menu anchored under its button, with no entrance animation. */
@Composable
fun YsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    actions: List<SheetAction>,
    anchorHeight: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    if (!expanded) return
    val c = LocalYsColors.current
    val drop = with(LocalDensity.current) { (anchorHeight + 4.dp).roundToPx() }
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, drop),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            modifier = modifier.widthIn(min = 212.dp, max = 300.dp),
            shape = RoundedCornerShape(22.dp),
            color = c.card,
            contentColor = c.ink,
            border = BorderStroke(1.dp, c.hairline),
            shadowElevation = 0.dp,
        ) {
            YsMenuCard(actions = actions, onDismiss = onDismiss)
        }
    }
}

@Composable
fun YsMenuCard(actions: List<SheetAction>, onDismiss: () -> Unit) {
    val c = LocalYsColors.current
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        actions.forEach { action ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = null,
                        indication = ripple(),
                        enabled = action.enabled,
                    ) {
                        onDismiss()
                        action.onClick()
                    }
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = when {
                        !action.enabled -> c.inkFaint.copy(alpha = 0.45f)
                        action.destructive -> c.danger
                        else -> c.inkMuted
                    },
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = when {
                        !action.enabled -> c.inkFaint.copy(alpha = 0.6f)
                        action.destructive -> c.danger
                        else -> c.ink
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A three-dot button and the menu it owns, in one box so the menu can anchor. */
@Composable
fun YsOverflowButton(
    actions: List<SheetAction>,
    contentDescription: String = "More options",
    modifier: Modifier = Modifier,
    icon: ImageVector = YsIcons.More,
) {
    var open by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf(0) }
    Box(modifier = modifier.onGloballyPositioned { anchor = it.size.height }) {
        YsIconButton(icon = icon, onClick = { open = true }, contentDescription = contentDescription)
        YsMenu(
            expanded = open,
            onDismiss = { open = false },
            actions = actions,
            anchorHeight = with(LocalDensity.current) { anchor.toDp() },
        )
    }
}

/** The rounded-square compose / add button that floats over the list. */
@Composable
fun ComposeFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = YsIcons.Plus,
    contentDescription: String = "Add contact",
) {
    val c = LocalYsColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(stiffness = 800f, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "fab",
    )
    Box(
        modifier = modifier
            .scale(scale)
            .size(58.dp)
            .shadow(14.dp, RoundedCornerShape(20.dp), clip = false, ambientColor = c.accent.copy(alpha = 0.35f), spotColor = c.accent.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(20.dp))
            .background(c.accent)
            .clickable(interactionSource = interaction, indication = ripple(bounded = false), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = c.onAccent, modifier = Modifier.size(27.dp))
    }
}

/** The common header: optional back, a title, and trailing actions. */
@Composable
fun YsTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    val c = LocalYsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            YsIconButton(icon = YsIcons.Back, onClick = onBack, contentDescription = "Back")
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onBack != null) 4.dp else 16.dp),
        )
        actions()
    }
}

/** A section heading inside a form or detail page, with an optional trailing verb. */
@Composable
fun YsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionIcon: ImageVector = YsIcons.Plus,
    onAction: (() -> Unit)? = null,
) {
    val c = LocalYsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = c.ink,
            modifier = Modifier.weight(1f),
        )
        if (onAction != null && actionLabel != null) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(interactionSource = null, indication = ripple(bounded = false), onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(actionIcon, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
        }
    }
}

/** One UI confirmation dialog: 28dp corners, title, message, two text buttons. */
@Composable
fun YsConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    dismissLabel: String = "Cancel",
) {
    val c = LocalYsColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, style = MaterialTheme.typography.headlineSmall, color = c.ink) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm() }) {
                Text(confirmLabel, color = if (destructive) c.danger else c.accent, style = MaterialTheme.typography.titleMedium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = c.inkMuted, style = MaterialTheme.typography.titleMedium)
            }
        },
    )
}
