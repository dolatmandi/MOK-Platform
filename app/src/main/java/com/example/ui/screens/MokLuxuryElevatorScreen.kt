package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ElevatorFloor
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokNavySlate
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ArchitecturalCorridor(
    val tagKey: String,
    val title: String,
    val routeKey: String
)

private data class ArchitecturalFloor(
    val floor: ElevatorFloor,
    val corridors: List<ArchitecturalCorridor>
)

private enum class ElevatorRidePhase {
    IDLE,
    DOORS_CLOSING,
    MOVING,
    ARRIVED_DOORS_OPENING
}

private data class ElevatorRideRequest(
    val startFloorNumber: Int,
    val targetFloorNumber: Int,
    val floorTitle: String,
    val corridorTitle: String?,
    val routeKey: String,
    val floorPayload: ElevatorFloor?,
    val isCorridorRoute: Boolean
)

private val BrushedBronzeFrameBrush: Brush
    get() = Brush.linearGradient(
        colors = listOf(
            Color(0xFF6B4818),
            Color(0xFFB38632),
            GoldLight,
            Color(0xFFC2963E),
            Color(0xFF5D3F15)
        )
    )

private val ObsidianMarbleBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            MokMidnight,
            MokDeepNavy,
            Color(0xFF081B34),
            MokMidnight
        )
    )

/**
 * MOK Architectural Luxury Tower Elevator ("آسانسور لوکس ۵ طبقه MOK"):
 * Inspired by Milad Tower's panoramic glass shaft and 5-star hotel bronze/marble cabins.
 * Combines realistic doors closing -> vertical skyline transit -> arrival corridor reveal -> route entry.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoldenElevatorModal(
    floors: List<ElevatorFloor>,
    currentRouteKey: String = "",
    onDismiss: () -> Unit,
    onEnterFloorRoute: (ElevatorFloor) -> Unit,
    onEnterRouteKey: ((String) -> Unit)? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val architecturalFloors = remember {
        listOf(
            ArchitecturalFloor(
                floor = ElevatorFloor(
                    id = "floor_1",
                    floorNumber = 1,
                    title = "طبقه ۱: تشکل‌ها",
                    sectionName = "تشکل‌ها",
                    intro = "انجمن‌های دانش‌آموزی، دانشجویی، شهروندی و تشکل‌های آزاد موسیقی کرمانشاه",
                    services = "انتخاب تشکل، عضویت عمومی/تخصصی و دسترسی به کانون‌ها",
                    audience = "دانش‌آموزان، دانشجویان، شهروندان و فعالان مستقل",
                    routeKey = "COMMUNITY",
                    sortOrder = 1
                ),
                corridors = listOf(
                    ArchitecturalCorridor("SECTOR_STUDENT", "دانش‌آموزی", "SECTOR_STUDENT"),
                    ArchitecturalCorridor("SECTOR_UNIVERSITY", "دانشجویی", "SECTOR_UNIVERSITY"),
                    ArchitecturalCorridor("SECTOR_CIVIC", "شهروندی آزاد", "SECTOR_CIVIC"),
                    ArchitecturalCorridor("SECTOR_MUSICIANS", "نوازندگان و موزیسین‌ها", "SECTOR_MUSICIANS"),
                    ArchitecturalCorridor("ORG_TRACKS", "نقشه انتخاب تشکل", "ORG_TRACKS")
                )
            ),
            ArchitecturalFloor(
                floor = ElevatorFloor(
                    id = "floor_2",
                    floorNumber = 2,
                    title = "طبقه ۲: اجراها",
                    sectionName = "اجراها",
                    intro = "۴ فضای اجرا: تالارها، کلوب‌ها، باشگاه‌ها و خانه‌ها",
                    services = "تالارهای رسمی، کلوب‌ها، باشگاه‌ها و خانه‌های موسیقی",
                    audience = "تماشاگران، نوازندگان و گروه‌های موسیقی",
                    routeKey = "PERFORMANCES",
                    sortOrder = 2
                ),
                corridors = listOf(
                    ArchitecturalCorridor("PERFORMANCES", "اجراها و فضاها", "PERFORMANCES"),
                    ArchitecturalCorridor("SARAYE_NAVAZANDEGAN", "سرای نوازندگان", "SARAYE_NAVAZANDEGAN"),
                    ArchitecturalCorridor("CLUBS", "کلوب‌ها و باشگاه‌ها", "CLUBS"),
                    ArchitecturalCorridor("QUICK_ACCESS", "دسترسی سریع بخش‌های MOK (باشگاه‌ها)", "QUICK_ACCESS")
                )
            ),
            ArchitecturalFloor(
                floor = ElevatorFloor(
                    id = "floor_3",
                    floorNumber = 3,
                    title = "طبقه ۳: برنامه‌ها",
                    sectionName = "برنامه‌ها",
                    intro = "رویدادها، کارگاه‌ها، پویش‌ها، ارک موسیقی، گروه‌نوازی و اخبار MOK",
                    services = "ثبت‌نام رویدادها، کارگاه‌ها و گروه‌نوازی",
                    audience = "عموم علاقه‌مندان و هنرجویان",
                    routeKey = "PROGRAMS",
                    sortOrder = 3
                ),
                corridors = listOf(
                    ArchitecturalCorridor("PROGRAMS", "رویدادها و کارگاه‌ها", "PROGRAMS"),
                    ArchitecturalCorridor("CAMPAIGNS", "پویش‌های رنگی و فراخوان‌ها", "CAMPAIGNS"),
                    ArchitecturalCorridor("TALENT_PLAN", "ارک موسیقی", "TALENT_PLAN"),
                    ArchitecturalCorridor("BAND", "گروه‌نوازی", "BAND"),
                    ArchitecturalCorridor("NEWS", "اخبار MOK", "NEWS")
                )
            ),
            ArchitecturalFloor(
                floor = ElevatorFloor(
                    id = "floor_4",
                    floorNumber = 4,
                    title = "طبقه ۴: نمایشگاه موسیقی",
                    sectionName = "نمایشگاه موسیقی",
                    intro = "نمایشگاه‌های ساز، نمایشگاه‌های کتاب، نمایشگاه‌های اکسسوری مرتبط با موسیقی و نمایشگاه نقاشی روی سازها",
                    services = "معرفی نمایشگاه‌های همکار بدون واسطه",
                    audience = "هنرجویان، نوازندگان و علاقه‌مندان",
                    routeKey = "STORES",
                    sortOrder = 4
                ),
                corridors = listOf(
                    ArchitecturalCorridor("STORES_INSTRUMENTS", "نمایشگاه‌های ساز", "STORES"),
                    ArchitecturalCorridor("STORES_BOOKS", "نمایشگاه‌های کتاب", "STORES"),
                    ArchitecturalCorridor("STORES_ACCESSORIES", "نمایشگاه‌های اکسسوری مرتبط با موسیقی", "STORES"),
                    ArchitecturalCorridor("STORES_PAINTING", "نمایشگاه نقاشی روی سازها", "STORES")
                )
            ),
            ArchitecturalFloor(
                floor = ElevatorFloor(
                    id = "floor_5",
                    floorNumber = 5,
                    title = "طبقه ۵: برگ\u200Cریزان",
                    sectionName = "برگ\u200Cریزان",
                    intro = "نمایشگاه، ویدئوهای منتخب آپارات و آثار برگزیده تأییدشده جامعه موسیقی",
                    services = "مشاهده برترین اجراها و آثار برگزیده استان",
                    audience = "عموم مخاطبان هنر و موسیقی",
                    routeKey = "BARG_RIZAN",
                    sortOrder = 5
                ),
                corridors = listOf(
                    ArchitecturalCorridor("BARG_RIZAN", "آثار برگزیده برگ\u200Cریزان", "BARG_RIZAN"),
                    ArchitecturalCorridor("POSITIONS", "۴ دسته‌بندی و Angels", "POSITIONS"),
                    ArchitecturalCorridor("ARC_MUSIC", "ARC MUSIC", "ARC_MUSIC")
                )
            )
        )
    }

    val coreRouteKeys = remember {
        setOf(
            "PERFORMANCES", "SARAYE_NAVAZANDEGAN", "CLUBS", "COMMUNITY",
            "POSITIONS", "BARG_RIZAN", "PROGRAMS", "CAMPAIGNS", "STORES", "ARC_MUSIC"
        )
    }
    val extraAdminFloors = remember(floors) {
        floors.filter {
            it.active &&
                (it.floorNumber > 10 || it.routeKey.uppercase() !in coreRouteKeys)
        }.sortedBy { it.floorNumber }
    }

    val currentArchFloor = remember(currentRouteKey, architecturalFloors) {
        architecturalFloors.firstOrNull { arch ->
            currentRouteKey.isNotBlank() && (
                currentRouteKey.equals(arch.floor.routeKey, ignoreCase = true) ||
                    arch.corridors.any { it.routeKey.equals(currentRouteKey, ignoreCase = true) }
                )
        }?.floor
    }
    val initialFloorNumber = (currentArchFloor?.floorNumber ?: 1L).toInt()

    var expandedFloorId by remember(currentRouteKey) {
        mutableStateOf(currentArchFloor?.id)
    }

    var activeRide by remember { mutableStateOf<ElevatorRideRequest?>(null) }
    var ridePhase by remember { mutableStateOf(ElevatorRidePhase.IDLE) }
    var displayedFloorNumber by remember(initialFloorNumber) { mutableIntStateOf(initialFloorNumber) }
    val doorClosureAnim = remember { Animatable(0f) }
    val shaftTravelAnim = remember { Animatable(0f) }
    val corridorZoomAnim = remember { Animatable(0.97f) }

    val dispatchDestination: (ElevatorRideRequest) -> Unit = remember(onDismiss, onEnterFloorRoute, onEnterRouteKey) {
        { req ->
            onDismiss()
            if (req.isCorridorRoute && onEnterRouteKey != null) {
                onEnterRouteKey(req.routeKey)
            } else if (req.floorPayload != null) {
                onEnterFloorRoute(req.floorPayload)
            } else if (onEnterRouteKey != null) {
                onEnterRouteKey(req.routeKey)
            } else {
                onEnterFloorRoute(
                    ElevatorFloor(
                        id = req.routeKey.lowercase(),
                        title = req.floorTitle,
                        routeKey = req.routeKey
                    )
                )
            }
        }
    }

    val startRideOrNavigate: (ElevatorRideRequest) -> Unit = { req ->
        if (reduceMotion) {
            dispatchDestination(req)
        } else if (activeRide == null) {
            activeRide = req
        }
    }

    // Fast, silky-smooth ~980ms cinematic elevator sequence (doors close -> vertical ascent/descent -> doors open onto corridor)
    LaunchedEffect(activeRide) {
        val ride = activeRide ?: return@LaunchedEffect
        displayedFloorNumber = ride.startFloorNumber
        doorClosureAnim.snapTo(0f)
        shaftTravelAnim.snapTo(0f)
        corridorZoomAnim.snapTo(0.97f)

        // Phase 1: Doors closing (~220ms)
        ridePhase = ElevatorRidePhase.DOORS_CLOSING
        doorClosureAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )

        // Phase 2: Moving through Milad-inspired glass shaft (~420ms)
        ridePhase = ElevatorRidePhase.MOVING
        val floorDiff = abs(ride.targetFloorNumber - ride.startFloorNumber).coerceAtLeast(1)
        val stepDelay = (390L / floorDiff).coerceAtLeast(75L)
        val stepJob = launch {
            if (ride.targetFloorNumber == ride.startFloorNumber) {
                delay(240L)
            } else {
                val range = if (ride.targetFloorNumber > ride.startFloorNumber) {
                    (ride.startFloorNumber + 1)..ride.targetFloorNumber
                } else {
                    (ride.startFloorNumber - 1) downTo ride.targetFloorNumber
                }
                for (floorStep in range) {
                    delay(stepDelay)
                    displayedFloorNumber = floorStep
                }
            }
        }
        shaftTravelAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
        stepJob.join()
        displayedFloorNumber = ride.targetFloorNumber

        // Phase 3: Arrival -> Doors open onto luxury marble corridor (~340ms)
        ridePhase = ElevatorRidePhase.ARRIVED_DOORS_OPENING
        launch {
            corridorZoomAnim.animateTo(
                targetValue = 1.03f,
                animationSpec = tween(durationMillis = 330, easing = FastOutSlowInEasing)
            )
        }
        doorClosureAnim.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
        delay(60L)
        dispatchDestination(ride)
        activeRide = null
        ridePhase = ElevatorRidePhase.IDLE
    }

    val elevatorColors = com.example.ui.theme.rememberMokResolvedColors(
        componentId = "chrome_elevator_modal",
        sectionId = com.example.ui.theme.MokThemeSections.ACCESS,
        defaultContainerColor = MokMidnight,
        defaultBackgroundColor = MokDeepNavy,
        defaultTitleColor = GoldLight,
        defaultTextColor = WarmWhite,
        defaultBorderColor = GoldAccent
    )
    val sheetBg = if (elevatorColors.hasSurfaceOverride || elevatorColors.hasBackgroundOverride) {
        elevatorColors.containerColor
    } else {
        MokMidnight
    }
    val sheetBrush = elevatorColors.surfaceGradientBrush()
        ?: if (elevatorColors.hasSurfaceOverride || elevatorColors.hasBackgroundOverride) {
            Brush.verticalGradient(listOf(elevatorColors.containerColor, elevatorColors.backgroundColor))
        } else {
            ObsidianMarbleBrush
        }

    com.example.ui.components.MokAdaptiveModalBottomSheet(
        onDismissRequest = {
            if (activeRide != null) {
                val pending = activeRide!!
                activeRide = null
                dispatchDestination(pending)
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = sheetBg,
        showDragHandle = false,
        maxHeightFraction = 0.94f,
        modifier = Modifier.testTag("golden_elevator_sheet")
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetBrush),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 960.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Architectural Transom & Digital Floor Indicator
                ElevatorDigitalTransomBar(
                    displayedFloorNumber = displayedFloorNumber,
                    activeRide = activeRide,
                    ridePhase = ridePhase,
                    currentSectionName = activeRide?.floorTitle ?: currentArchFloor?.sectionName ?: "لابی مرکزی MOK",
                    onClose = {
                        if (activeRide != null) {
                            val pending = activeRide!!
                            activeRide = null
                            dispatchDestination(pending)
                        } else {
                            onDismiss()
                        }
                    }
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWideLayout = maxWidth >= 680.dp
                    if (isWideLayout) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            LuxuryElevatorCabinViewport(
                                activeRide = activeRide,
                                ridePhase = ridePhase,
                                doorClosureProgress = doorClosureAnim.value,
                                shaftTravelProgress = shaftTravelAnim.value,
                                corridorZoom = corridorZoomAnim.value,
                                displayedFloorNumber = displayedFloorNumber,
                                onSkipTransit = {
                                    activeRide?.let { req ->
                                        activeRide = null
                                        dispatchDestination(req)
                                    }
                                },
                                modifier = Modifier
                                    .weight(0.45f)
                                    .height(456.dp)
                            )

                            LuxuryElevatorFloorControlPanel(
                                architecturalFloors = architecturalFloors,
                                extraAdminFloors = extraAdminFloors,
                                currentRouteKey = currentRouteKey,
                                expandedFloorId = expandedFloorId,
                                isTransitActive = activeRide != null,
                                onToggleExpand = { id ->
                                    expandedFloorId = if (expandedFloorId == id) null else id
                                },
                                onSelectFloor = { floor ->
                                    startRideOrNavigate(
                                        ElevatorRideRequest(
                                            startFloorNumber = initialFloorNumber,
                                            targetFloorNumber = floor.floorNumber.toInt().coerceIn(1, 99),
                                            floorTitle = floor.title,
                                            corridorTitle = null,
                                            routeKey = floor.routeKey,
                                            floorPayload = floor,
                                            isCorridorRoute = false
                                        )
                                    )
                                },
                                onSelectCorridor = { floor, corridor ->
                                    startRideOrNavigate(
                                        ElevatorRideRequest(
                                            startFloorNumber = initialFloorNumber,
                                            targetFloorNumber = floor.floorNumber.toInt().coerceIn(1, 5),
                                            floorTitle = floor.sectionName.ifBlank { floor.title },
                                            corridorTitle = corridor.title,
                                            routeKey = corridor.routeKey,
                                            floorPayload = null,
                                            isCorridorRoute = true
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .weight(0.55f)
                                    .height(456.dp)
                            )
                        }
                    } else {
                        val viewportHeight by animateDpAsState(
                            targetValue = if (activeRide != null) 232.dp else 168.dp,
                            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 240),
                            label = "elevator_viewport_height"
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LuxuryElevatorCabinViewport(
                                activeRide = activeRide,
                                ridePhase = ridePhase,
                                doorClosureProgress = doorClosureAnim.value,
                                shaftTravelProgress = shaftTravelAnim.value,
                                corridorZoom = corridorZoomAnim.value,
                                displayedFloorNumber = displayedFloorNumber,
                                onSkipTransit = {
                                    activeRide?.let { req ->
                                        activeRide = null
                                        dispatchDestination(req)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(viewportHeight)
                            )

                            LuxuryElevatorFloorControlPanel(
                                architecturalFloors = architecturalFloors,
                                extraAdminFloors = extraAdminFloors,
                                currentRouteKey = currentRouteKey,
                                expandedFloorId = expandedFloorId,
                                isTransitActive = activeRide != null,
                                onToggleExpand = { id ->
                                    expandedFloorId = if (expandedFloorId == id) null else id
                                },
                                onSelectFloor = { floor ->
                                    startRideOrNavigate(
                                        ElevatorRideRequest(
                                            startFloorNumber = initialFloorNumber,
                                            targetFloorNumber = floor.floorNumber.toInt().coerceIn(1, 99),
                                            floorTitle = floor.title,
                                            corridorTitle = null,
                                            routeKey = floor.routeKey,
                                            floorPayload = floor,
                                            isCorridorRoute = false
                                        )
                                    )
                                },
                                onSelectCorridor = { floor, corridor ->
                                    startRideOrNavigate(
                                        ElevatorRideRequest(
                                            startFloorNumber = initialFloorNumber,
                                            targetFloorNumber = floor.floorNumber.toInt().coerceIn(1, 5),
                                            floorTitle = floor.sectionName.ifBlank { floor.title },
                                            corridorTitle = corridor.title,
                                            routeKey = corridor.routeKey,
                                            floorPayload = null,
                                            isCorridorRoute = true
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 320.dp, max = 420.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElevatorDigitalTransomBar(
    displayedFloorNumber: Int,
    activeRide: ElevatorRideRequest?,
    ridePhase: ElevatorRidePhase,
    currentSectionName: String,
    onClose: () -> Unit
) {
    val goingUp = activeRide != null && activeRide.targetFloorNumber >= activeRide.startFloorNumber
    val statusText = when (ridePhase) {
        ElevatorRidePhase.IDLE -> "کابین آماده حرکت"
        ElevatorRidePhase.DOORS_CLOSING -> "در حال بستن درها..."
        ElevatorRidePhase.MOVING -> if (goingUp) "در حال صعود..." else "در حال فرود..."
        ElevatorRidePhase.ARRIVED_DOORS_OPENING -> "رسیدیم به مقصد"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF040F20),
        border = BorderStroke(1.5.dp, BrushedBronzeFrameBrush),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("elevator_digital_indicator")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF040F20),
                            Color(0xFF0E2342),
                            Color(0xFF040F20)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Illuminated Satin-Brass Floor Display Matrix
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.2.dp, BrushedBronzeFrameBrush),
                modifier = Modifier.size(width = 64.dp, height = 46.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ridePhase == ElevatorRidePhase.MOVING) {
                        Icon(
                            imageVector = if (goingUp) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            contentDescription = if (goingUp) "صعود" else "فرود",
                            tint = GoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                    AnimatedContent(
                        targetState = displayedFloorNumber,
                        transitionSpec = { fadeIn(tween(110)) togetherWith fadeOut(tween(110)) },
                        label = "digital_floor_digit"
                    ) { num ->
                        MokText(
                            text = JalaliCalendar.toPersianDigits(num.toString()),
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Apartment,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    MokText(
                        text = "آسانسور لوکس ۵ طبقه MOK",
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                MokText(
                    text = "$statusText • $currentSectionName",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmWhite.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("elevator_close_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "بستن آسانسور",
                    tint = GoldLight
                )
            }
        }
    }
}

@Composable
private fun LuxuryElevatorCabinViewport(
    activeRide: ElevatorRideRequest?,
    ridePhase: ElevatorRidePhase,
    doorClosureProgress: Float,
    shaftTravelProgress: Float,
    corridorZoom: Float,
    displayedFloorNumber: Int,
    onSkipTransit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val goingUp = activeRide != null && activeRide.targetFloorNumber >= activeRide.startFloorNumber

    val ambientShimmer: Float = if (reduceMotion) {
        0.2f
    } else {
        val infinite = rememberInfiniteTransition(label = "cabin_ambient_glass")
        val v by infinite.animateFloat(
            initialValue = -0.25f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glass_glint"
        )
        v
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MokMidnight,
        border = BorderStroke(1.8.dp, BrushedBronzeFrameBrush),
        shadowElevation = 10.dp,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .testTag("elevator_cabin_viewport")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (ridePhase) {
                ElevatorRidePhase.ARRIVED_DOORS_OPENING -> {
                    // 5-Star Luxury Architectural Corridor revealed behind parting doors
                    Image(
                        painter = painterResource(id = R.drawable.img_mok_luxury_corridor),
                        contentDescription = "راهروی طبقه مقصد MOK",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = corridorZoom
                                scaleY = corridorZoom
                            }
                            .testTag("elevator_corridor_reveal")
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MokMidnight.copy(alpha = 0.56f),
                                        Color.Transparent,
                                        MokMidnight.copy(alpha = 0.82f)
                                    )
                                )
                            )
                    )
                }

                ElevatorRidePhase.MOVING -> {
                    // Panoramic glass shaft view inspired by Milad Tower ascending/descending over dusk skyline
                    val travelDir = if (goingUp) 1f else -1f
                    Image(
                        painter = painterResource(id = R.drawable.img_mok_elevator_shaft),
                        contentDescription = "چشم‌انداز شیشه‌ای شفت آسانسور MOK",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.06f
                                scaleY = 1.26f
                                translationY = travelDir * (shaftTravelProgress - 0.5f) * 90f
                            }
                    )
                    // Subtle warm 2700K architectural tower light beacons passing smoothly along shaft mullions
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val offsetPhase = (shaftTravelProgress * 2.5f) % 1f
                        for (i in 0..3) {
                            val rawY = ((i * 0.28f) + if (goingUp) offsetPhase else (1f - offsetPhase)) % 1f
                            val y = rawY * h
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        GoldLight.copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(w * 0.14f, y),
                                end = Offset(w * 0.86f, y),
                                strokeWidth = 2.2f
                            )
                        }
                    }
                }

                else -> {
                    // IDLE or DOORS_CLOSING: Luxury Marble & Satin-Bronze Panoramic Elevator Cabin
                    Image(
                        painter = painterResource(id = R.drawable.img_mok_elevator_cabin),
                        contentDescription = "فضای داخلی کابین لوکس برج MOK",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MokMidnight.copy(alpha = 0.30f),
                                        Color.Transparent,
                                        MokMidnight.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )
                }
            }

            // Subtle 2700K warm architectural ceiling cove illumination + low-iron glass reflection sheen
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Concealed warm ceiling cove light
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            GoldLight.copy(alpha = 0.24f),
                            GoldAccent.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.24f
                    ),
                    size = Size(w, h * 0.24f)
                )

                // Thin satin-bronze left & right glass frame mullions
                drawLine(
                    color = GoldAccent.copy(alpha = 0.55f),
                    start = Offset(10.dp.toPx(), 0f),
                    end = Offset(10.dp.toPx(), h),
                    strokeWidth = 1.4.dp.toPx()
                )
                drawLine(
                    color = GoldAccent.copy(alpha = 0.55f),
                    start = Offset(w - 10.dp.toPx(), 0f),
                    end = Offset(w - 10.dp.toPx(), h),
                    strokeWidth = 1.4.dp.toPx()
                )

                // Soft diagonal glass sheen reflection
                if (!reduceMotion && ridePhase == ElevatorRidePhase.IDLE) {
                    val shimmerX = w * ambientShimmer
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                WarmWhite.copy(alpha = 0.09f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerX - w * 0.18f, 0f),
                            end = Offset(shimmerX + w * 0.18f, h)
                        )
                    )
                }
            }

            // Physical Brushed-Bronze Double Doors Overlay (slides inward cleanly during closing, parts on arrival)
            if (doorClosureProgress > 0.01f) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("elevator_doors_overlay")
                ) {
                    val w = size.width
                    val h = size.height
                    val halfW = w / 2f
                    val panelWidth = halfW * doorClosureProgress.coerceIn(0f, 1f)

                    if (panelWidth > 1f) {
                        val leftDoorBrush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0A1628),
                                Color(0xFF172740),
                                Color(0xFF2B3544),
                                Color(0xFF7D5A27)
                            ),
                            startX = 0f,
                            endX = panelWidth
                        )
                        val rightDoorBrush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF7D5A27),
                                Color(0xFF2B3544),
                                Color(0xFF172740),
                                Color(0xFF0A1628)
                            ),
                            startX = w - panelWidth,
                            endX = w
                        )

                        // Left door panel
                        drawRect(brush = leftDoorBrush, topLeft = Offset.Zero, size = Size(panelWidth, h))
                        // Fluted glass inlay slit near inner door edge
                        if (panelWidth > 28f) {
                            drawRect(
                                color = GoldLight.copy(alpha = 0.16f),
                                topLeft = Offset(panelWidth - 18f, h * 0.08f),
                                size = Size(5f, h * 0.84f)
                            )
                        }
                        // Satin bronze inner edge
                        drawLine(
                            brush = BrushedBronzeFrameBrush,
                            start = Offset(panelWidth - 1.5f, 0f),
                            end = Offset(panelWidth - 1.5f, h),
                            strokeWidth = 3f
                        )

                        // Right door panel
                        val rightStart = w - panelWidth
                        drawRect(brush = rightDoorBrush, topLeft = Offset(rightStart, 0f), size = Size(panelWidth, h))
                        if (panelWidth > 28f) {
                            drawRect(
                                color = GoldLight.copy(alpha = 0.16f),
                                topLeft = Offset(rightStart + 13f, h * 0.08f),
                                size = Size(5f, h * 0.84f)
                            )
                        }
                        drawLine(
                            brush = BrushedBronzeFrameBrush,
                            start = Offset(rightStart + 1.5f, 0f),
                            end = Offset(rightStart + 1.5f, h),
                            strokeWidth = 3f
                        )

                        // Warm 2700K seam glow when doors meet at center
                        if (doorClosureProgress > 0.88f) {
                            drawLine(
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        GoldLight.copy(alpha = 0.65f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(halfW, 0f),
                                end = Offset(halfW, h),
                                strokeWidth = 2.5f
                            )
                        }
                    }
                }
            }

            // Architectural Bottom Caption & Active Destination Overlay
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (activeRide != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MokMidnight.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.72f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MeetingRoom,
                                    contentDescription = null,
                                    tint = GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    MokText(
                                        text = if (ridePhase == ElevatorRidePhase.ARRIVED_DOORS_OPENING) {
                                            "ورود به ${activeRide.floorTitle}"
                                        } else {
                                            "مقصد: ${activeRide.floorTitle} (طبقه ${JalaliCalendar.toPersianDigits(displayedFloorNumber.toString())})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WarmWhite,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!activeRide.corridorTitle.isNullOrBlank()) {
                                        MokText(
                                            text = "راهرو: ${activeRide.corridorTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldLight
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = onSkipTransit,
                                modifier = Modifier.testTag("elevator_skip_ride_btn")
                            ) {
                                MokText(
                                    text = "ورود سریع",
                                    color = GoldAccent,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MokMidnight.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MokText(
                                text = "طبقه یا راهروی داخلی موردنظر خود را از پنل برنز و سنگ انتخاب کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite.copy(alpha = 0.92f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LuxuryElevatorFloorControlPanel(
    architecturalFloors: List<ArchitecturalFloor>,
    extraAdminFloors: List<ElevatorFloor>,
    currentRouteKey: String,
    expandedFloorId: String?,
    isTransitActive: Boolean,
    onToggleExpand: (String) -> Unit,
    onSelectFloor: (ElevatorFloor) -> Unit,
    onSelectCorridor: (ElevatorFloor, ArchitecturalCorridor) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("golden_elevator_list"),
        contentPadding = PaddingValues(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(architecturalFloors, key = { _, arch -> arch.floor.id }) { idx, arch ->
            val floor = arch.floor
            val isCurrentFloor = currentRouteKey.isNotBlank() && (
                currentRouteKey.equals(floor.routeKey, ignoreCase = true) ||
                    arch.corridors.any { it.routeKey.equals(currentRouteKey, ignoreCase = true) }
                )
            val isExpanded = expandedFloorId == floor.id
            val floorAccent = elevatorAccentForFloor(floor.routeKey)

            StaggeredLuxuryReveal(index = idx) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isCurrentFloor) MokNavySlate else MokDeepNavy.copy(alpha = 0.95f),
                    border = BorderStroke(
                        width = if (isCurrentFloor) 1.8.dp else 1.dp,
                        brush = if (isCurrentFloor) BrushedBronzeFrameBrush
                        else Brush.linearGradient(
                            listOf(
                                GoldAccent.copy(alpha = 0.34f),
                                GoldHairline.copy(alpha = 0.16f)
                            )
                        )
                    ),
                    shadowElevation = if (isCurrentFloor) 6.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("elevator_floor_${floor.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Illuminated Tactile Brass Floor Button + Architectural Thumbnail
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Image(
                                    painter = painterResource(id = elevatorThumbForFloor(floor.routeKey)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCurrentFloor) GoldAccent else MokMidnight,
                                    border = BorderStroke(1.3.dp, MetallicGoldBrush),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        MokText(
                                            text = JalaliCalendar.toPersianDigits("${floor.floorNumber}"),
                                            color = if (isCurrentFloor) LuxuryBlack else GoldLight,
                                            fontWeight = FontWeight.Normal,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isTransitActive) {
                                        onToggleExpand(floor.id)
                                    },
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MokText(
                                        text = floor.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = WarmWhite,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isCurrentFloor) {
                                        BetmoAccentBadge(
                                            text = "طبقه فعلی",
                                            accentColor = GoldAccent
                                        )
                                    }
                                }
                                MokText(
                                    text = floor.intro,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreamBg.copy(alpha = 0.80f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { onSelectFloor(floor) },
                                enabled = !isTransitActive,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCurrentFloor) GoldAccent else Color(0xFF17355D),
                                    contentColor = if (isCurrentFloor) LuxuryBlack else GoldLight,
                                    disabledContainerColor = Color(0xFF17355D).copy(alpha = 0.55f),
                                    disabledContentColor = GoldLight.copy(alpha = 0.6f)
                                ),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("elevator_enter_${floor.routeKey}")
                            ) {
                                MokText("ورود", fontWeight = FontWeight.Normal)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isTransitActive) { onToggleExpand(floor.id) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("elevator_expand_${floor.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText(
                                text = if (isExpanded) {
                                    "بستن راهروهای داخلی"
                                } else {
                                    "مشاهده ${JalaliCalendar.toPersianDigits("${arch.corridors.size}")} راهرو داخلی"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = GoldLight
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                arch.corridors.forEach { corridor ->
                                    AssistChip(
                                        onClick = { onSelectCorridor(floor, corridor) },
                                        enabled = !isTransitActive,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = null,
                                                tint = GoldAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        label = {
                                            MokText(
                                                text = corridor.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Normal,
                                                color = WarmWhite
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MokMidnight.copy(alpha = 0.92f)
                                        ),
                                        border = BorderStroke(1.dp, floorAccent.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .testTag("elevator_corridor_${corridor.tagKey}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (extraAdminFloors.isNotEmpty()) {
            item {
                MokText(
                    text = "سایر طبقات ثبت‌شده در مدیریت",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
                )
            }
            items(extraAdminFloors, key = { it.id }) { customFloor ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MokDeepNavy,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("elevator_floor_${customFloor.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            MokText(
                                text = customFloor.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmWhite,
                                fontWeight = FontWeight.Normal
                            )
                            if (customFloor.intro.isNotBlank()) {
                                MokText(
                                    text = customFloor.intro,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamBg.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Button(
                            onClick = { onSelectFloor(customFloor) },
                            enabled = !isTransitActive,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF17355D),
                                contentColor = GoldLight
                            ),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("elevator_enter_${customFloor.routeKey}")
                        ) {
                            MokText("ورود", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

@DrawableRes
private fun elevatorThumbForFloor(routeKey: String): Int = when (routeKey.uppercase()) {
    "PERFORMANCES" -> R.drawable.img_venue_hall_stage
    "SARAYE_NAVAZANDEGAN" -> R.drawable.img_inst_tar_setar
    "CLUBS" -> R.drawable.img_inst_daf
    "COMMUNITY" -> R.drawable.img_mok_luxury_corridor
    "POSITIONS" -> R.drawable.img_inst_piano
    "BARG_RIZAN" -> R.drawable.img_inst_violin
    "PROGRAMS" -> R.drawable.img_hero_music_world
    "CAMPAIGNS" -> R.drawable.img_inst_vocals
    "STORES" -> R.drawable.img_inst_guitar
    else -> R.drawable.img_mok_elevator_cabin
}

private fun elevatorAccentForFloor(routeKey: String): Color = when (routeKey.uppercase()) {
    "PERFORMANCES" -> StageBurgundy
    "SARAYE_NAVAZANDEGAN" -> TraditionalJade
    "CLUBS" -> ClassicalNavy
    "PROGRAMS" -> FestivalAmber
    "COMMUNITY" -> TraditionalJade
    else -> DeepGold
}
