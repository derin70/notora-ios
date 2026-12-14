package com.notora.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.notora.app.NavSection
import com.notora.app.data.DayOfWeekTr
import com.notora.app.data.ExpenseCategory
import com.notora.app.data.MoodLevel
import com.notora.app.data.NotoraState
import com.notora.app.data.StudyMode
import com.notora.app.data.TaskPriority
import com.notora.app.theme.LocalNotoraColors
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import notora.composeapp.generated.resources.Res
import notora.composeapp.generated.resources.banner_budget
import notora.composeapp.generated.resources.banner_fitness
import notora.composeapp.generated.resources.banner_habits
import notora.composeapp.generated.resources.banner_university
import notora.composeapp.generated.resources.banner_workspace
import notora.composeapp.generated.resources.notora_logo
import notora.composeapp.generated.resources.tpl_blank
import notora.composeapp.generated.resources.tpl_book
import notora.composeapp.generated.resources.tpl_cornell
import notora.composeapp.generated.resources.tpl_project
import notora.composeapp.generated.resources.tpl_weekly
import notora.composeapp.generated.resources.tpl_workout
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

val PaletteColors = listOf(
    0xFF6366F1L, 0xFF0EA5E9L, 0xFF10B981L, 0xFFF59E0BL,
    0xFFEF4444L, 0xFFEC4899L, 0xFF8B5CF6L, 0xFF14B8A6L
)

val StickyColors = listOf(
    0xFFFEF08AL, // Soft Post-it Yellow
    0xFFC4B5FDL, // Lavender
    0xFFA7F3D0L, // Mint
    0xFFBAE6FDL, // Sky
    0xFFFBCFE8L, // Rose
    0xFF232630L  // Obsidian Dark
)

val PageIcons = listOf("✦", "◆", "●", "▲", "■", "◈", "◎", "★")
val HabitIcons = listOf("✦", "◆", "●", "▲", "■", "◈", "◎", "★")

val CoverVisualOptions = listOf(
    "tpl_blank" to "Obsidyen Minimal",
    "tpl_cornell" to "Cornell Akademik",
    "tpl_weekly" to "Haftalık Değerlendirme",
    "tpl_project" to "Proje Mimarisi",
    "tpl_book" to "Kitap & Okuma",
    "tpl_workout" to "Spor & Antrenman",
    "workspace" to "Obsidyen Dalga",
    "university" to "Akademik Cam",
    "fitness" to "Zümrüt Nabız",
    "budget" to "Finans Altın",
    "habits" to "Aurora Odak"
)

fun bannerResourceForKey(key: String): DrawableResource? = when (key) {
    "workspace" -> Res.drawable.banner_workspace
    "fitness" -> Res.drawable.banner_fitness
    "budget" -> Res.drawable.banner_budget
    "university" -> Res.drawable.banner_university
    "habits" -> Res.drawable.banner_habits
    "tpl_blank" -> Res.drawable.tpl_blank
    "tpl_cornell" -> Res.drawable.tpl_cornell
    "tpl_weekly" -> Res.drawable.tpl_weekly
    "tpl_project" -> Res.drawable.tpl_project
    "tpl_book" -> Res.drawable.tpl_book
    "tpl_workout" -> Res.drawable.tpl_workout
    else -> null
}

fun moodIcon(mood: MoodLevel): ImageVector = when (mood) {
    MoodLevel.GREAT -> Icons.Rounded.Whatshot
    MoodLevel.GOOD -> Icons.Rounded.SentimentSatisfiedAlt
    MoodLevel.OKAY -> Icons.Rounded.SentimentNeutral
    MoodLevel.TIRED -> Icons.Rounded.Bedtime
    MoodLevel.STRESSED -> Icons.Rounded.Bolt
}

fun studyModeIcon(mode: StudyMode): ImageVector = when (mode) {
    StudyMode.DEEP_WORK -> Icons.Rounded.Psychology
    StudyMode.REVIEW -> Icons.AutoMirrored.Rounded.MenuBook
    StudyMode.PROBLEM_SOLVING -> Icons.Rounded.Edit
    StudyMode.PROJECT -> Icons.Rounded.Code
    StudyMode.ROUTINE -> Icons.Rounded.FreeBreakfast
}

fun expenseCategoryIcon(cat: ExpenseCategory): ImageVector = when (cat) {
    ExpenseCategory.SUBSCRIPTIONS -> Icons.Rounded.Autorenew
    ExpenseCategory.FOOD -> Icons.Rounded.Restaurant
    ExpenseCategory.TRANSPORT -> Icons.Rounded.DirectionsTransit
    ExpenseCategory.EDUCATION -> Icons.Rounded.School
    ExpenseCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    ExpenseCategory.BILLS -> Icons.Rounded.Bolt
    ExpenseCategory.ENTERTAINMENT -> Icons.Rounded.Movie
    ExpenseCategory.OTHER -> Icons.Rounded.Inventory2
}

fun todayLocalDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

fun todayDayOfWeekTr(): DayOfWeekTr =
    DayOfWeekTr.fromIso(todayLocalDate().dayOfWeek.isoDayNumber)

fun lastNDates(n: Int): List<LocalDate> {
    val today = todayLocalDate()
    return (n - 1 downTo 0).map { today.minus(DatePeriod(days = it)) }
}

fun formatTurkishDate(date: LocalDate): String {
    val months = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
    val dayName = DayOfWeekTr.fromIso(date.dayOfWeek.isoDayNumber).label
    return "${date.dayOfMonth} ${months[date.monthNumber - 1]} ${date.year}, $dayName"
}

fun formatShortTurkishDate(date: LocalDate): String {
    val months = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
    return "${date.dayOfMonth} ${months[date.monthNumber - 1]}"
}

fun parseDateOrNull(iso: String): LocalDate? = try {
    if (iso.isBlank()) null else LocalDate.parse(iso.trim())
} catch (_: Exception) { null }

fun daysUntilIso(iso: String): Int? {
    val target = parseDateOrNull(iso) ?: return null
    return todayLocalDate().daysUntil(target)
}

fun formatDurationBrief(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val days = safe / 86400
    val hours = (safe % 86400) / 3600
    val mins = (safe % 3600) / 60
    return when {
        days > 0 -> "${days}g ${hours}s ${mins}dk"
        hours > 0 -> "${hours}s ${mins}dk"
        else -> "${mins}dk"
    }
}

fun formatMoneyTr(amount: Double): String {
    val rounded = amount.roundToInt()
    val str = kotlin.math.abs(rounded).toString()
    val sb = StringBuilder()
    str.reversed().forEachIndexed { i, c ->
        if (i > 0 && i % 3 == 0) sb.append('.')
        sb.append(c)
    }
    val prefix = if (rounded < 0) "-" else ""
    return "${prefix}₺${sb.reverse()}"
}

fun formatDecimal1(value: Double): String {
    val r = (value * 10.0).roundToInt() / 10.0
    return r.toString()
}

fun calculateMinutesBetween(startHHmm: String, endHHmm: String): Int {
    return try {
        val s = startHHmm.split(":")
        val e = endHHmm.split(":")
        ((e[0].toInt() * 60 + e[1].toInt()) - (s[0].toInt() * 60 + s[1].toInt())).coerceAtLeast(0)
    } catch (_: Exception) { 0 }
}

@Composable
fun priorityColor(priority: TaskPriority): Color {
    val c = LocalNotoraColors.current
    return when (priority) {
        TaskPriority.URGENT -> c.danger
        TaskPriority.HIGH -> c.warning
        TaskPriority.MEDIUM -> c.info
        TaskPriority.LOW -> c.textMuted
    }
}

@Composable
fun studyModeColor(mode: StudyMode): Color {
    val c = LocalNotoraColors.current
    return when (mode) {
        StudyMode.DEEP_WORK -> c.accent
        StudyMode.REVIEW -> c.info
        StudyMode.PROBLEM_SOLVING -> c.warning
        StudyMode.PROJECT -> c.purple
        StudyMode.ROUTINE -> c.success
    }
}

/**
 * Staggered spring entrance animation (Linear / Craft Docs style fluid 120Hz reveal).
 */
fun Modifier.animateEnter(index: Int = 0): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay((index.coerceAtMost(8) * 32L))
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 260)
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 18f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow)
    )
    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = offsetY
    }
}

fun Modifier.springClickable(
    scaleDown: Float = 0.965f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
    )
    this
        .scale(scale)
        .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
}

@Composable
fun NotoraLogoImage(size: Dp = 32.dp) {
    Image(
        painter = painterResource(Res.drawable.notora_logo),
        contentDescription = "Notora",
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.26f))
    )
}

@Composable
fun VisualHeroBanner(
    bannerKey: String,
    title: String,
    subtitle: String,
    badge: String? = null,
    height: Dp = 148.dp,
    action: (@Composable () -> Unit)? = null
) {
    val colors = LocalNotoraColors.current
    val res = bannerResourceForKey(bannerKey) ?: Res.drawable.banner_workspace
    val shape = RoundedCornerShape(20.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(1.dp, if (colors.isDark) colors.specular else colors.border, shape)
    ) {
        val isCompactPhone = maxWidth < 460.dp
        Image(
            painter = painterResource(res),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Multi-stop cinematic gradient scrim for crisp legibility + luminous artwork glow on the right
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF00D0F16),
                        0.48f to Color(0xC80E111A),
                        0.82f to Color(0x6E121624),
                        1.0f to Color(0x45161B2C)
                    )
                )
        )
        // Subtle top luminous highlight hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color(0x38FFFFFF), Color(0x14FFFFFF), Color.Transparent)))
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isCompactPhone) 15.dp else 26.dp, vertical = if (isCompactPhone) 14.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.13f))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            badge,
                            fontSize = if (isCompactPhone) 9.sp else 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF1F5F9),
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(if (isCompactPhone) 6.dp else 9.dp))
                }
                Text(
                    text = title,
                    fontSize = if (isCompactPhone) 19.sp else 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF9FAFB),
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        fontSize = if (isCompactPhone) 11.5.sp else 13.sp,
                        lineHeight = if (isCompactPhone) 16.sp else 19.sp,
                        color = Color(0xFFD1D5DB),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (action != null) {
                Spacer(Modifier.width(if (isCompactPhone) 10.dp else 14.dp))
                action()
            }
        }
    }
}

@Composable
fun NotoraCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    containerColor: Color? = null,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalNotoraColors.current
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.984f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
    )
    val baseBorder = borderColor ?: colors.border
    val animatedBorder by animateColorAsState(
        targetValue = if (onClick != null && hovered) colors.accent.copy(alpha = 0.55f) else baseBorder,
        animationSpec = tween(180)
    )
    val baseFill = containerColor ?: colors.card
    val animatedFill by animateColorAsState(
        targetValue = if (onClick != null && hovered && containerColor == null) {
            if (colors.isDark) Color(0xFF1D212C) else Color(0xFFFCFDFE)
        } else baseFill,
        animationSpec = tween(180)
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .hoverable(interactionSource)
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(interactionSource = interactionSource, indication = LocalIndication.current) { onClick() }
                else Modifier
            ),
        shape = shape,
        color = animatedFill,
        border = BorderStroke(1.dp, animatedBorder),
        shadowElevation = if (colors.isDark) 0.dp else if (hovered && onClick != null) 4.dp else 1.5.dp
    ) {
        Box(
            modifier = Modifier.then(
                if (colors.isDark && containerColor == null) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0.0f to colors.specular.copy(alpha = 0.055f),
                            0.28f to Color.Transparent
                        )
                    )
                } else Modifier
            )
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun SegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNotoraColors.current
    val outerShape = RoundedCornerShape(12.dp)
    BoxWithConstraints(modifier = modifier) {
        val canScroll = constraints.hasBoundedWidth
        Row(
            modifier = Modifier
                .clip(outerShape)
                .background(colors.cardElevated)
                .border(1.dp, colors.border, outerShape)
                .then(if (canScroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(3.5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val hovered by interactionSource.collectIsHoveredAsState()
                val bg by animateColorAsState(
                    when {
                        selected -> colors.card
                        hovered -> colors.card.copy(alpha = 0.45f)
                        else -> Color.Transparent
                    },
                    tween(180)
                )
                val bdr by animateColorAsState(
                    if (selected) (if (colors.isDark) colors.specular else colors.border) else Color.Transparent,
                    tween(180)
                )
                val txt by animateColorAsState(
                    if (selected) colors.textPrimary else colors.textSecondary,
                    tween(180)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(bg)
                        .border(1.dp, bdr, RoundedCornerShape(9.dp))
                        .hoverable(interactionSource)
                        .springClickable(0.95f) { onSelect(idx) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = txt,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text,
            color = color,
            fontSize = 10.8.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    val colors = LocalNotoraColors.current
    Text(
        text.uppercase(),
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textMuted,
        letterSpacing = 1.05.sp
    )
}

@Composable
fun PageHeader(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    val colors = LocalNotoraColors.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (action != null) {
            Spacer(Modifier.width(12.dp))
            action()
        }
    }
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalNotoraColors.current
    NotoraCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = if (colors.isDark) 0.12f else 0.08f), Color.Transparent),
                        center = Offset(340f, 0f),
                        radius = 280f
                    )
                )
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.09f))))
                            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    value,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun WeeklyBarChart(
    bars: List<Pair<String, Int>>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalNotoraColors.current
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(bars) { revealed = true }

    Row(
        modifier = modifier.fillMaxWidth().height(118.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEachIndexed { idx, (label, value) ->
            val targetRatio = if (revealed) (value.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f) else 0.05f
            val animRatio by animateFloatAsState(
                targetValue = targetRatio,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
            )
            val isToday = idx == bars.lastIndex
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (value > 0) {
                    Text(
                        "$value",
                        fontSize = 10.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) accent else colors.textMuted,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .weight(1f, fill = false)
                        .fillMaxHeight(animRatio * 0.74f)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(
                            if (value > 0) {
                                Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.55f)))
                            } else {
                                Brush.verticalGradient(listOf(colors.border, colors.border.copy(alpha = 0.4f)))
                            }
                        )
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    label,
                    fontSize = 10.5.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (isToday) colors.textPrimary else colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

data class DonutSlice(val label: String, val value: Double, val color: Color)

@Composable
fun DonutPieChart(
    slices: List<DonutSlice>,
    centerTitle: String,
    centerSubtitle: String,
    size: Dp = 196.dp
) {
    val colors = LocalNotoraColors.current
    val total = slices.sumOf { it.value }.coerceAtLeast(0.01)
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(slices) { appeared = true }
    val sweepAnim by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 560)
    )

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val strokePx = 24.dp.toPx()
            val diameter = this.size.minDimension - strokePx
            val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            if (slices.isEmpty() || slices.sumOf { it.value } <= 0.0) {
                drawArc(
                    color = colors.border,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )
            } else {
                var startAngle = -90f
                slices.forEach { s ->
                    val sweep = ((s.value / total) * 360.0).toFloat() * sweepAnim
                    if (sweep > 0.5f) {
                        val gap = if (slices.size > 1) 2.5f else 0f
                        drawArc(
                            color = s.color,
                            startAngle = startAngle + gap / 2f,
                            sweepAngle = (sweep - gap).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTitle, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, letterSpacing = (-0.4).sp)
            Text(centerSubtitle, fontSize = 11.sp, color = colors.textMuted)
        }
    }
}

@Composable
fun ColorPickerRow(selectedHex: Long, onSelect: (Long) -> Unit) {
    val colors = LocalNotoraColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PaletteColors.forEach { hex ->
            val selected = hex == selectedHex
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .then(if (selected) Modifier.border(2.5.dp, colors.textPrimary, CircleShape) else Modifier)
                    .springClickable(0.9f) { onSelect(hex) }
            )
        }
    }
}

@Composable
fun EmojiPickerRow(emojis: List<String>, selected: String, onSelect: (String) -> Unit) {
    val colors = LocalNotoraColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        emojis.take(8).forEach { emoji ->
            val isSel = emoji == selected
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isSel) colors.accentSoft else colors.cardElevated)
                    .border(1.dp, if (isSel) colors.accent else Color.Transparent, RoundedCornerShape(9.dp))
                    .springClickable(0.92f) { onSelect(emoji) },
                contentAlignment = Alignment.Center
            ) { Text(emoji, fontSize = 15.sp, color = if (isSel) colors.accent else colors.textPrimary) }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String? = null,
    accentColor: Color? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalNotoraColors.current
    val tint = accentColor ?: colors.accent
    NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(34.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0.08f))))
                    .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Spacer(Modifier.height(5.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            if (buttonLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) { Text(buttonLabel, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    emoji: String,
    title: String,
    subtitle: String,
    buttonLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val mappedIcon = when {
        emoji.contains("📑") || emoji.contains("PDF") -> Icons.Rounded.PictureAsPdf
        emoji.contains("🎓") || emoji.contains("📚") -> Icons.Rounded.School
        emoji.contains("🔔") -> Icons.Rounded.NotificationsActive
        emoji.contains("🛡️") || emoji.contains("🔥") -> Icons.Rounded.Shield
        emoji.contains("💳") || emoji.contains("💰") -> Icons.Rounded.AccountBalanceWallet
        emoji.contains("🏋") || emoji.contains("💪") -> Icons.Rounded.FitnessCenter
        emoji.contains("✅") || emoji.contains("☑") -> Icons.Rounded.TaskAlt
        emoji.contains("📅") || emoji.contains("🗓") -> Icons.Rounded.CalendarMonth
        emoji.contains("📌") -> Icons.AutoMirrored.Rounded.StickyNote2
        else -> Icons.Rounded.AutoAwesome
    }
    EmptyStateCard(
        icon = mappedIcon,
        title = title,
        subtitle = subtitle,
        buttonLabel = buttonLabel,
        onAction = onAction
    )
}

@Composable
fun CommandPaletteDialog(
    state: NotoraState,
    onDismiss: () -> Unit,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scaleAnim by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
    )
    val alphaAnim by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(180)
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .heightIn(max = 540.dp)
                .graphicsLayer {
                    scaleX = scaleAnim
                    scaleY = scaleAnim
                    alpha = alphaAnim
                },
            shape = RoundedCornerShape(20.dp),
            color = colors.glass,
            border = BorderStroke(1.dp, if (colors.isDark) colors.specular else colors.border),
            tonalElevation = 12.dp,
            shadowElevation = 24.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Komut çalıştır, modüle git veya ara...", fontSize = 13.5.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.accent) },
                    trailingIcon = { StatusPill("ESC", colors.textMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SectionLabel("Hızlı Aksiyonlar")
                    Spacer(Modifier.height(4.dp))
                    val actions = listOf(
                        Triple("Yeni Not Sayfası Oluştur", Icons.AutoMirrored.Rounded.NoteAdd) {
                            state.createNote("Yeni Not")
                            onNavigate(NavSection.NOTES)
                            onDismiss()
                        },
                        Triple("PDF / E-Kitap Stüdyosunu Aç", Icons.AutoMirrored.Rounded.MenuBook) {
                            onNavigate(NavSection.PDF_STUDIO)
                            onDismiss()
                        },
                        Triple("Yeni Masaüstü Post-it Ekle", Icons.AutoMirrored.Rounded.StickyNote2) {
                            state.addStickyNote("Hızlı Post-it", "", 0xFFFEF08A, openWidget = true)
                            onDismiss()
                        },
                        Triple("Mini Pomodoro Widget Aç/Kapat", Icons.Rounded.Timer) {
                            state.showPomodoroWidget = !state.showPomodoroWidget
                            onDismiss()
                        },
                        Triple(if (ws.darkTheme) "Açık Temaya Geç" else "Koyu Temaya Geç", Icons.Rounded.Contrast) {
                            state.toggleDarkTheme()
                            onDismiss()
                        }
                    ).filter { q.isEmpty() || it.first.lowercase().contains(q) }

                    actions.forEach { (label, icon, act) ->
                        CommandRow(icon = icon, title = label, tag = "Aksiyon", onClick = act)
                    }

                    Spacer(Modifier.height(10.dp))
                    SectionLabel("Modüller")
                    Spacer(Modifier.height(4.dp))
                    NavSection.entries
                        .filter { q.isEmpty() || it.label.lowercase().contains(q) }
                        .forEach { sec ->
                            CommandRow(sec.icon, sec.label, "Sayfa") {
                                onNavigate(sec)
                                onDismiss()
                            }
                        }

                    if (q.isNotEmpty()) {
                        val noteHits = ws.notes.filter {
                            it.title.lowercase().contains(q) || it.blocks.any { b -> b.content.lowercase().contains(q) }
                        }.take(5)
                        val todoHits = ws.todos.filter { it.title.lowercase().contains(q) }.take(5)
                        val courseHits = ws.courses.filter { it.name.lowercase().contains(q) || it.code.lowercase().contains(q) }.take(5)
                        val pdfHits = ws.pdfDocuments.filter { it.title.lowercase().contains(q) }.take(5)

                        if (noteHits.isNotEmpty() || todoHits.isNotEmpty() || courseHits.isNotEmpty() || pdfHits.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            SectionLabel("Eşleşen İçerikler")
                            Spacer(Modifier.height(4.dp))
                            noteHits.forEach { n ->
                                CommandRow(Icons.Rounded.Description, n.title, "Not") {
                                    state.selectedNoteId = n.id
                                    onNavigate(NavSection.NOTES)
                                    onDismiss()
                                }
                            }
                            pdfHits.forEach { p ->
                                CommandRow(Icons.Rounded.PictureAsPdf, p.title, "PDF") {
                                    state.activePdfDocId = p.id
                                    onNavigate(NavSection.PDF_STUDIO)
                                    onDismiss()
                                }
                            }
                            todoHits.forEach { t ->
                                CommandRow(Icons.Rounded.CheckCircle, t.title, "Görev") {
                                    onNavigate(NavSection.TASKS)
                                    onDismiss()
                                }
                            }
                            courseHits.forEach { c ->
                                CommandRow(Icons.Rounded.School, "${c.code} ${c.name}", c.day.shortLabel) {
                                    onNavigate(NavSection.UNIVERSITY)
                                    onDismiss()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModuleNotificationBox(
    title: String,
    subtitle: String,
    enabled: Boolean,
    accent: Color,
    onToggle: (Boolean) -> Unit,
    pills: List<String> = emptyList(),
    selectedOption: String? = null,
    options: List<String> = emptyList(),
    onSelectOption: ((String) -> Unit)? = null,
    onTestNotify: (() -> Unit)? = null
) {
    val colors = LocalNotoraColors.current
    NotoraCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (enabled) accent.copy(alpha = 0.42f) else colors.border,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = if (enabled) 0.18f else 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (enabled) accent else colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text(subtitle, fontSize = 11.5.sp, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onTestNotify != null && enabled) {
                    OutlinedButton(
                        onClick = onTestNotify,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp),
                        modifier = Modifier.height(28.dp)
                    ) { Text("Test", fontSize = 10.5.sp) }
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
        }
        if (enabled && (pills.isNotEmpty() || options.isNotEmpty())) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pills.forEach { p -> StatusPill(p, accent) }
                options.forEach { opt ->
                    val sel = opt == selectedOption
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) accent else colors.cardElevated)
                            .border(1.dp, if (sel) accent else colors.border, RoundedCornerShape(8.dp))
                            .springClickable(0.93f) { onSelectOption?.invoke(opt) }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(opt, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (sel) Color.White else colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandRow(icon: ImageVector, title: String, tag: String, onClick: () -> Unit) {
    val colors = LocalNotoraColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bg by animateColorAsState(if (hovered) colors.accentSoft else Color.Transparent, tween(140))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .hoverable(interactionSource)
            .springClickable(0.98f) { onClick() }
            .padding(horizontal = 11.dp, vertical = 9.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = if (hovered) colors.accent else colors.textSecondary, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        StatusPill(tag, if (hovered) colors.accent else colors.textMuted)
    }
}
