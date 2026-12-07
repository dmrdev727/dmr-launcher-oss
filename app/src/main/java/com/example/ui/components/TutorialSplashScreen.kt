package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.runtime.DisposableEffect
import com.example.R

data class TutorialStep(
    val title: String,
    val subtitle: String,
    val description: String,
    val icon: ImageVector,
    val accentIcon: ImageVector,
    val tip: String
)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun TutorialSplashScreen(
    onDismiss: () -> Unit
) {
    val steps = listOf(
        TutorialStep(
            title = stringResource(R.string.tutorial_step1_title),
            subtitle = stringResource(R.string.tutorial_step1_subtitle),
            description = stringResource(R.string.tutorial_step1_desc),
            icon = Icons.Default.KeyboardArrowDown,
            accentIcon = Icons.Default.Notifications,
            tip = stringResource(R.string.tutorial_step1_tip)
        ),
        TutorialStep(
            title = stringResource(R.string.tutorial_step2_title),
            subtitle = stringResource(R.string.tutorial_step2_subtitle),
            description = stringResource(R.string.tutorial_step2_desc),
            icon = Icons.Default.KeyboardArrowUp,
            accentIcon = Icons.Default.Apps,
            tip = stringResource(R.string.tutorial_step2_tip)
        ),
        TutorialStep(
            title = stringResource(R.string.tutorial_step3_title),
            subtitle = stringResource(R.string.tutorial_step3_subtitle),
            description = stringResource(R.string.tutorial_step3_desc),
            icon = Icons.AutoMirrored.Default.ArrowForward,
            accentIcon = Icons.Default.Search,
            tip = stringResource(R.string.tutorial_step3_tip)
        ),
        TutorialStep(
            title = stringResource(R.string.tutorial_step4_title),
            subtitle = stringResource(R.string.tutorial_step4_subtitle),
            description = stringResource(R.string.tutorial_step4_desc),
            icon = Icons.Default.Search,
            accentIcon = Icons.Default.Check,
            tip = stringResource(R.string.tutorial_step4_tip)
        ),
        TutorialStep(
            title = stringResource(R.string.tutorial_step5_title),
            subtitle = stringResource(R.string.tutorial_step5_subtitle),
            description = stringResource(R.string.tutorial_step5_desc),
            icon = Icons.Default.TouchApp,
            accentIcon = Icons.Default.MoreVert,
            tip = stringResource(R.string.tutorial_step5_tip)
        ),
        TutorialStep(
            title = stringResource(R.string.tutorial_step6_title),
            subtitle = stringResource(R.string.tutorial_step6_subtitle),
            description = stringResource(R.string.tutorial_step6_desc),
            icon = Icons.Default.GridView,
            accentIcon = Icons.Default.Add,
            tip = stringResource(R.string.tutorial_step6_tip)
        ),
        TutorialStep(
            title = stringResource(R.string.tutorial_step7_title),
            subtitle = stringResource(R.string.tutorial_step7_subtitle),
            description = stringResource(R.string.tutorial_step7_desc),
            icon = Icons.Default.Folder,
            accentIcon = Icons.Default.CreateNewFolder,
            tip = stringResource(R.string.tutorial_step7_tip)
        ),
        TutorialStep(
            title = stringResource(R.string.tutorial_step8_title),
            subtitle = stringResource(R.string.tutorial_step8_subtitle),
            description = stringResource(R.string.tutorial_step8_desc),
            icon = Icons.Default.Settings,
            accentIcon = Icons.Default.Tune,
            tip = stringResource(R.string.tutorial_step8_tip)
        )
    )

    var currentStepIndex by remember { mutableIntStateOf(0) }
    val currentStep = steps[currentStepIndex]

    var totalHorizontalDrag by remember { mutableFloatStateOf(0f) }
    var hasSwiped by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 50.dp.toPx() } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.let { w ->
                w.setDimAmount(0f)
                w.setBackgroundDrawableResource(android.R.color.transparent)
                w.setWindowAnimations(0)
                w.setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                w.setFlags(
                    android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                )
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(w, false)
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
            (view.parent as? android.view.View)?.fitsSystemWindows = false
            onDispose {}
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxAvailableHeight = maxHeight
            // Calculate a uniform height for step content based on available screen bounds so all pages share the exact same size
            val uniformStepContentHeight = 350.dp.coerceAtMost(maxAvailableHeight - 190.dp).coerceAtLeast(260.dp)

            Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .testTag("tutorial_dialog_card")
                        .pointerInput(currentStepIndex) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    totalHorizontalDrag = 0f
                                    hasSwiped = false
                                },
                                onDragEnd = {
                                    if (!hasSwiped) {
                                        if (totalHorizontalDrag <= -swipeThresholdPx && currentStepIndex < steps.size - 1) {
                                            currentStepIndex++
                                        } else if (totalHorizontalDrag >= swipeThresholdPx && currentStepIndex > 0) {
                                            currentStepIndex--
                                        }
                                    }
                                    totalHorizontalDrag = 0f
                                },
                                onDragCancel = { totalHorizontalDrag = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    totalHorizontalDrag += dragAmount
                                    if (!hasSwiped) {
                                        if (totalHorizontalDrag <= -swipeThresholdPx && currentStepIndex < steps.size - 1) {
                                            hasSwiped = true
                                            currentStepIndex++
                                        } else if (totalHorizontalDrag >= swipeThresholdPx && currentStepIndex > 0) {
                                            hasSwiped = true
                                            currentStepIndex--
                                        }
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header Bar: Title and Skip Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.tutorial_header_title),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.tutorial_step_progress, currentStepIndex + 1, steps.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("tutorial_skip_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.tutorial_action_skip),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Animated Step Content
                        AnimatedContent(
                            targetState = currentStepIndex,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    slideInHorizontally(initialOffsetX = { it }) + fadeIn() togetherWith
                                            slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
                                } else {
                                    slideInHorizontally(initialOffsetX = { -it }) + fadeIn() togetherWith
                                            slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
                                }
                            },
                            label = "tutorial_step_transition"
                        ) { targetIndex ->
                            val step = steps[targetIndex]
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(uniformStepContentHeight)
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Illustration Container
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.primaryContainer,
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = step.icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = step.accentIcon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = step.subtitle,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = step.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        lineHeight = 20.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                // Helpful Tip Card
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.tutorial_tip_format, step.tip),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Page Indicators (Dots)
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            steps.indices.forEach { index ->
                                val isSelected = index == currentStepIndex
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(if (isSelected) 10.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                        )
                                        .clickable { currentStepIndex = index }
                                )
                            }
                        }

                        // Navigation Buttons: Back & Next/Get Started
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentStepIndex > 0) {
                                OutlinedButton(
                                    onClick = { currentStepIndex-- },
                                    modifier = Modifier.testTag("tutorial_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.tutorial_action_prev_step),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.tutorial_action_back))
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            Button(
                                onClick = {
                                    if (currentStepIndex < steps.size - 1) {
                                        currentStepIndex++
                                    } else {
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier.testTag("tutorial_next_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(
                                    text = if (currentStepIndex == steps.size - 1) stringResource(R.string.tutorial_action_get_started) else stringResource(R.string.tutorial_action_next),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (currentStepIndex == steps.size - 1) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
