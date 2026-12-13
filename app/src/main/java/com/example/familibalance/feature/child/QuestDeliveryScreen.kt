package com.example.familibalance.feature.child

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.net.toUri
import android.widget.Toast
import androidx.compose.material3.OutlinedTextField
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.*
import com.example.familibalance.data.model.*
import com.example.familibalance.data.push.rememberPushPermissionRequester
import com.example.familibalance.data.storage.*
import com.example.familibalance.util.*
import androidx.compose.foundation.relocation.bringIntoViewRequester
import kotlinx.coroutines.launch
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.example.familibalance.R
import com.example.familibalance.ui.theme.*
import com.example.familibalance.ui.theme.icons.ClayIcon
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.LockIconSlot
import com.example.familibalance.feature.child.components.CameraCaptureScreen

@Composable
fun QuestDeliveryScreen(
    questName: String,
    rewardText: String,
    modifier: Modifier = Modifier,
    photoRequired: Boolean = true,
    initialPhotoUrl: String? = null,
    initialComment: String = "",
    questDescription: String? = null,
    onSendClick: (comment: String, photoUri: Uri?) -> Unit,
    onBackClick: () -> Unit
) {
    // Страховка от IllegalStateException "No ActivityResultRegistryOwner":
    // LocalContext может быть переопределён (LocalizedAppContent, окна Dialog),
    // поэтому owner берём из реальной Activity через LocalActivity.
    val activity = LocalActivity.current
    val registryOwner = activity as? ActivityResultRegistryOwner
    if (registryOwner != null) {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
            QuestDeliveryScreenContent(
                questName = questName,
                rewardText = rewardText,
                photoRequired = photoRequired,
                initialPhotoUrl = initialPhotoUrl,
                initialComment = initialComment,
                questDescription = questDescription,
                onSendClick = onSendClick,
                onBackClick = onBackClick,
                modifier = modifier
            )
        }
    } else {
        QuestDeliveryScreenContent(
            questName = questName,
            rewardText = rewardText,
            photoRequired = photoRequired,
            initialPhotoUrl = initialPhotoUrl,
            initialComment = initialComment,
            questDescription = questDescription,
            onSendClick = onSendClick,
            onBackClick = onBackClick,
            modifier = modifier
        )
    }
}

// Toast'ы в колбэках камеры (ActivityResult) — не composable-контекст,
// поэтому stringResource там недоступен; context.getString здесь оправдан.
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
private fun QuestDeliveryScreenContent(
    questName: String,
    rewardText: String,
    modifier: Modifier = Modifier,
    photoRequired: Boolean = true,
    initialPhotoUrl: String? = null,
    initialComment: String = "",
    questDescription: String? = null,
    onSendClick: (comment: String, photoUri: Uri?) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var commentText by rememberSaveable { mutableStateOf(initialComment) }
    // URI храним строкой: rememberSaveable + String гарантированно
    // переживают process death (камера — отдельная Activity).
    var capturedImageUriString by rememberSaveable { mutableStateOf<String?>(initialPhotoUrl) }
    val capturedImageUri = capturedImageUriString?.let {
        runCatching { it.toUri() }.getOrNull()
    }
    // Файл фото в filesDir/quest_photos — единственная копия. Удаляем его
    // только при явной отмене (стрелка «Назад»/системный back) или при
    // пересъёмке. Переключение вкладок и process death файл НЕ трогают —
    // иначе фото «слетало» бы при возврате на экран.
    var capturedPhotoFile by remember { mutableStateOf<java.io.File?>(null) }
    // Встроенная камера CameraX: процесс не уходит в фон,
    // поэтому OS не убивает приложение при съёмке фото.
    // rememberSaveable: при process death камера переоткроется,
    // а не «сбросится» на экран списка заданий.
    var showCamera by rememberSaveable { mutableStateOf(false) }
    // Блокирует «Назад»/повторную отправку, пока submitQuestForReview не вернётся:
    // иначе экран закрывался до завершения persist+push и пользователь видел
    // «выкидывание» на главный экран без подтверждения.
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    // Разрешение на уведомления просим в момент первой отправки квеста —
    // ребёнок уже понял, зачем они нужны («узнать о проверке родителем»).
    val requestNotifPermission = rememberPushPermissionRequester()

    // Вход/выход экрана — слайд справа + фейд, а не мгновенная подмена
    // списка заданий. Закрытие ждёт окончания анимации, поэтому
    // onBackClick() вызывается уже после неё.
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    var closeRequested by remember { mutableStateOf(false) }
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (closeRequested && visibleState.isIdle && !visibleState.currentState) {
            onBackClick()
        }
    }

    // Единая логика «Назад»: удаляем файл фото (квест не отправлен) и
    // закрываем экран. Во время отправки игнорируем — как disabled-кнопка.
    val handleBack = {
        if (!isSubmitting) {
            capturedPhotoFile?.delete()
            capturedPhotoFile = null
            closeRequested = true
            visibleState.targetState = false
        }
    }
    // Системный «Назад» = стрелка «Назад»: без BackHandler он уводил бы
    // на предыдущий destination, а delivery-экран «воскресал» при возврате.
    BackHandler { if (showCamera) showCamera = false else handleBack() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showCamera = true
        } else {
            Toast.makeText(context, context.getString(R.string.delivery_camera_permission), Toast.LENGTH_SHORT).show()
        }
    }

    val checkAndLaunchCamera = {
        val permissionCheck = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        )
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            showCamera = true
        } else {
            permissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    val scrollState = rememberScrollState()
    AnimatedVisibility(
        visibleState = visibleState,
        enter = slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it } +
            fadeIn(tween(200, easing = FastOutSlowInEasing)),
        exit = slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it } +
            fadeOut(tween(180, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize()
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            // imePadding ДО verticalScroll: видимая область сжимается под
            // клавиатуру, поле и кнопка отправки не перекрываются.
            .imePadding()
            .verticalScroll(scrollState)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Шапка
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = handleBack,
                enabled = !isSubmitting,
                modifier = Modifier
                    .size(40.dp)
                    .border(1.dp, GlassStroke, CircleShape)
                    .clip(CircleShape)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    GameIcon(
                        icon = GameIconType.ArrowBack,
                        size = 20.dp,
                        tint = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = questName,
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
        }

        if (!questDescription.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GlassBackground),
                border = BorderStroke(1.dp, GlassStroke)
            ) {
                Text(
                    text = questDescription,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Зона камеры / предпросмотра фото — только если квест требует фотоотчёт
        if (photoRequired) {
        val cameraDesc = stringResource(R.string.a11y_camera_hint)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .border(1.dp, GlassStroke, RoundedCornerShape(20.dp))
                .semantics { contentDescription = cameraDesc }
                .clickable { checkAndLaunchCamera() },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = GlassBackground)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (capturedImageUri != null) {
                    AsyncImage(
                        model = capturedImageUri,
                        contentDescription = stringResource(R.string.delivery_photo_desc),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        // Заглушка камеры — глиняная иконка вместо эмодзи:
                        // на 54 dp она должна совпадать по стилю с кнопками.
                        ClayIcon(type = CloudIconType.CAMERA, size = 54.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.delivery_camera_hint),
                            color = TextSecondary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        }

        if (photoRequired && capturedImageUri != null) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { checkAndLaunchCamera() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AccentColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentColor)
            ) {
                Text(stringResource(R.string.delivery_retake))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val keyboardController = LocalSoftwareKeyboardController.current
        // Поле ввода комментария
        OutlinedTextField(
            value = commentText,
            onValueChange = { commentText = it },
            placeholder = {
                Text(
                    stringResource(R.string.delivery_comment_hint),
                    color = TextSecondary.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )
            },
            minLines = 2,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusEvent { focusState ->
                    if (focusState.isFocused) {
                        coroutineScope.launch {
                            kotlinx.coroutines.delay(300)
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassBackground,
                unfocusedContainerColor = GlassBackground,
                focusedBorderColor = AccentColor,
                unfocusedBorderColor = GlassStroke,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Нижняя бирюзовая кнопка (активируется при наличии фото)
        Button(
            onClick = {
                isSubmitting = true
                FeedbackManager.playCoin(context, haptic)
                onSendClick(commentText, capturedImageUri)
                requestNotifPermission()
            },
            enabled = (!photoRequired || capturedImageUri != null) && !isSubmitting,
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentColor,
                contentColor = AccentOnColor,
                disabledContainerColor = GlassBackground,
                disabledContentColor = TextSecondary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = SpaceBgStart,
                    strokeWidth = 2.dp
                )
            } else {
                // Пока не приложено обязательное фото, кнопка заблокирована.
                LockIconSlot(
                    visible = photoRequired && capturedImageUri == null,
                    tint = TextSecondary
                )
                Text(
                    text = stringResource(R.string.delivery_submit),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Встроенная камера CameraX — полноэкранный оверлей внутри нашего
    // процесса: OS не уводит приложение в фон и не убивает его.
    if (showCamera) {
        CameraCaptureScreen(
            onImageCaptured = { file ->
                // Пересъёмка: предыдущий файл больше не нужен.
                capturedPhotoFile?.delete()
                capturedPhotoFile = file
                capturedImageUriString = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                ).toString()
                showCamera = false
            },
            onClose = { showCamera = false }
        )
    }

    // Полноэкранный оверлей загрузки: блокирует все касания до завершения submit
    if (isSubmitting) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SpaceBgStart.copy(alpha = 0.9f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = AccentColor)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.delivery_uploading),
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
    }
    }
}
