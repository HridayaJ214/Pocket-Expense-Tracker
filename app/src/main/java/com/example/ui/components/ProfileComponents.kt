package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.UserProfileEntity
import com.example.ui.ExpenseViewModel
import com.example.ui.theme.CremeBorder
import com.example.ui.theme.CremeSurface
import com.example.ui.theme.RoyalCaramel
import com.example.ui.theme.RoyalCaramelLight
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldDark
import com.example.ui.theme.RoyalGoldLight
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.furVelvetTexture
import com.example.ui.theme.wallTexturedCreme
import com.example.util.ProfileMediaManager
import java.io.File

private val GENDER_OPTIONS = listOf("Male", "Female", "Non-binary", "Prefer not to say")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()

    var fullName by remember { mutableStateOf(profile.fullName) }
    var contactNumber by remember { mutableStateOf(profile.contactNumber) }
    var email by remember { mutableStateOf(profile.email) }
    var age by remember { mutableStateOf(profile.age) }
    var gender by remember { mutableStateOf(profile.gender) }
    var occupation by remember { mutableStateOf(profile.occupation) }
    var upiId by remember { mutableStateOf(profile.upiId) }
    var paymentNote by remember { mutableStateOf(profile.paymentNote) }
    var hasUnsavedEdits by remember { mutableStateOf(false) }

    var showAvatarOptionsDialog by remember { mutableStateOf(false) }
    var showFullQrDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (!hasUnsavedEdits) {
            fullName = profile.fullName
            contactNumber = profile.contactNumber
            email = profile.email
            age = profile.age
            gender = profile.gender
            occupation = profile.occupation
            upiId = profile.upiId
            paymentNote = profile.paymentNote
        }
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { viewModel.updateProfilePhoto(it) }
        }
    )

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { viewModel.updatePaymentQr(it) }
        }
    )

    val hasProfilePhoto = remember(profile.profilePhotoPath) {
        profile.profilePhotoPath.isNotBlank() && File(profile.profilePhotoPath).exists()
    }
    val hasPaymentQr = remember(profile.paymentQrPath) {
        profile.paymentQrPath.isNotBlank() && File(profile.paymentQrPath).exists()
    }

    val completedFieldsCount = remember(
        profile.fullName,
        profile.profilePhotoPath,
        profile.contactNumber,
        profile.age,
        profile.gender,
        profile.paymentQrPath
    ) {
        listOf(
            profile.fullName.isNotBlank(),
            hasProfilePhoto,
            profile.contactNumber.isNotBlank(),
            profile.age.isNotBlank(),
            profile.gender.isNotBlank(),
            hasPaymentQr
        ).count { it }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .padding(horizontal = 16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // 1. Royal Profile Identity Hero Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalNavy),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RoyalGold.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .furVelvetTexture(baseColor = RoyalNavy, sheenColor = RoyalGold.copy(alpha = 0.22f))
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Profile Avatar with Camera Edit Badge
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .testTag("profile_avatar_button")
                            .clickable {
                                if (hasProfilePhoto) {
                                    showAvatarOptionsDialog = true
                                } else {
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, RoyalGold, CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(RoyalCaramel, RoyalGoldDark))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasProfilePhoto) {
                                val avatarRequest = remember(profile.profilePhotoPath) {
                                    ImageRequest.Builder(context)
                                        .data(File(profile.profilePhotoPath))
                                        .size(256)
                                        .crossfade(120)
                                        .build()
                                }
                                AsyncImage(
                                    model = avatarRequest,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else if (fullName.isNotBlank()) {
                                val initials = fullName
                                    .trim()
                                    .split(Regex("\\s+"))
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercaseChar().toString() }
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Add profile photo",
                                    tint = RoyalGoldLight,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        // Camera Badge
                        Surface(
                            shape = CircleShape,
                            color = RoyalGold,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.BottomEnd)
                                .border(1.5.dp, RoyalNavy, CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Change profile photo",
                                    tint = RoyalNavy,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = fullName.ifBlank { "Set Up Your Profile" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (occupation.isNotBlank()) {
                            Text(
                                text = occupation,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalGoldLight.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (contactNumber.isNotBlank()) {
                            Text(
                                text = contactNumber,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        } else if (occupation.isBlank()) {
                            Text(
                                text = "Tap avatar to upload photo",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalGoldLight.copy(alpha = 0.85f)
                            )
                        }

                        if (age.isNotBlank() || gender.isNotBlank()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                if (age.isNotBlank()) {
                                    ProfileHeroChip(text = "${age.trim()} yrs")
                                }
                                if (gender.isNotBlank()) {
                                    ProfileHeroChip(text = gender)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Completeness Progress Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (completedFieldsCount == 6) "Profile Complete" else "Profile Completeness",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$completedFieldsCount / 6",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { completedFieldsCount / 6f },
                    color = RoyalGold,
                    trackColor = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }

        // 2. Custom Payment QR Code Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CremeSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RoyalGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wallTexturedCreme()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RoyalGoldLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = null,
                                tint = RoyalNavy,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Receive Online Payments",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalNavy
                            )
                            Text(
                                text = "Custom payment QR code",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (hasPaymentQr) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RoyalGoldLight
                        ) {
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalGoldDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (hasPaymentQr) {
                    // Framed QR Display Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CremeBorder, RoundedCornerShape(16.dp))
                            .clickable { showFullQrDialog = true }
                            .testTag("profile_qr_preview")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val qrPreviewRequest = remember(profile.paymentQrPath) {
                                ImageRequest.Builder(context)
                                    .data(File(profile.paymentQrPath))
                                    .size(640)
                                    .crossfade(120)
                                    .build()
                            }
                            AsyncImage(
                                model = qrPreviewRequest,
                                contentDescription = "Custom Payment QR Code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(210.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )

                            if (fullName.isNotBlank()) {
                                Text(
                                    text = fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalNavy
                                )
                            }

                            if (upiId.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = RoyalGoldLight.copy(alpha = 0.65f),
                                    modifier = Modifier.clickable {
                                        copyToClipboard(context, "UPI ID", upiId.trim())
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = upiId.trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = RoyalNavy
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy UPI ID",
                                            tint = RoyalGoldDark,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = paymentNote.ifBlank { "Tap QR to view full-screen for scanning" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Primary QR Actions: Expand & Share
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showFullQrDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = RoyalCaramelLight,
                                contentColor = RoyalCaramel
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_expand_qr_button")
                        ) {
                            Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Expand", fontWeight = FontWeight.SemiBold)
                        }

                        FilledTonalButton(
                            onClick = {
                                ProfileMediaManager.shareQrImage(
                                    context = context,
                                    qrFilePath = profile.paymentQrPath,
                                    displayName = fullName,
                                    upiId = upiId
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = RoyalGoldLight,
                                contentColor = RoyalNavy
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_share_qr_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share QR", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Secondary QR Actions: Replace & Remove
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_replace_qr_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Replace QR", fontSize = 13.sp)
                        }

                        TextButton(
                            onClick = { viewModel.removePaymentQr() },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profile_remove_qr_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove", fontSize = 13.sp)
                        }
                    }
                } else {
                    // Empty QR Upload Dropzone
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoyalGoldLight.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, RoyalGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable {
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = RoyalNavy,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Text(
                                text = "Upload Your Payment QR",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalNavy
                            )

                            Text(
                                text = "Add your GPay, PhonePe, Paytm, or bank QR image so friends can scan and settle splits instantly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Button(
                                onClick = {
                                    qrPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalNavy,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_upload_qr_button")
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Choose QR Image", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // 3. Personal & Payment Details Form Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CremeSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CremeBorder.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wallTexturedCreme()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "PERSONAL DETAILS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Full Name
                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        hasUnsavedEdits = true
                    },
                    label = { Text("Full Name") },
                    placeholder = { Text("e.g. Aarav Sharma") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )

                // Contact Number
                OutlinedTextField(
                    value = contactNumber,
                    onValueChange = { input ->
                        contactNumber = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(18)
                        hasUnsavedEdits = true
                    },
                    label = { Text("Contact Number") },
                    placeholder = { Text("e.g. +91 98765 43210") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_phone_input")
                )

                // Age
                OutlinedTextField(
                    value = age,
                    onValueChange = { input ->
                        age = input.filter { it.isDigit() }.take(3)
                        hasUnsavedEdits = true
                    },
                    label = { Text("Age") },
                    placeholder = { Text("e.g. 26") },
                    leadingIcon = { Icon(Icons.Default.Cake, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_age_input")
                )

                // Gender Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Gender",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GENDER_OPTIONS.forEach { option ->
                            val isSelected = gender == option
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    gender = if (isSelected) "" else option
                                    hasUnsavedEdits = true
                                },
                                label = { Text(option) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalNavy,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = RoyalGold
                                ),
                                modifier = Modifier.testTag("profile_gender_${option.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                // Email Address (optional)
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        hasUnsavedEdits = true
                    },
                    label = { Text("Email Address (Optional)") },
                    placeholder = { Text("e.g. name@example.com") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_email_input")
                )

                // Occupation / Bio (optional)
                OutlinedTextField(
                    value = occupation,
                    onValueChange = {
                        occupation = it
                        hasUnsavedEdits = true
                    },
                    label = { Text("Occupation / Short Bio (Optional)") },
                    placeholder = { Text("e.g. Designer • Bengaluru") },
                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_occupation_input")
                )

                HorizontalDivider(
                    color = CremeBorder,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Text(
                    text = "ONLINE PAYMENT DETAILS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // UPI ID / Payment Handle
                OutlinedTextField(
                    value = upiId,
                    onValueChange = {
                        upiId = it
                        hasUnsavedEdits = true
                    },
                    label = { Text("UPI ID / Payment Handle") },
                    placeholder = { Text("e.g. aarav@okaxis") },
                    leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_upi_input")
                )

                // Payment Note
                OutlinedTextField(
                    value = paymentNote,
                    onValueChange = {
                        paymentNote = it
                        hasUnsavedEdits = true
                    },
                    label = { Text("Payment Note (Optional)") },
                    placeholder = { Text("e.g. Scan & pay via GPay / PhonePe") },
                    leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_payment_note_input")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        hasUnsavedEdits = false
                        viewModel.saveUserProfile(
                            UserProfileEntity(
                                id = 1,
                                fullName = fullName.trim(),
                                profilePhotoPath = profile.profilePhotoPath,
                                contactNumber = contactNumber.trim(),
                                email = email.trim(),
                                age = age.trim(),
                                gender = gender,
                                occupation = occupation.trim(),
                                upiId = upiId.trim(),
                                paymentNote = paymentNote.trim(),
                                paymentQrPath = profile.paymentQrPath
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalCaramel,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("profile_save_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasUnsavedEdits) "Save Changes" else "Save Profile",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // 4. Local Storage Privacy Notice
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = RoyalNavy,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "All profile details and payment QR images are stored locally on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Profile Photo Options Dialog
    if (showAvatarOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarOptionsDialog = false },
            title = { Text("Profile Photo", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose a new photo from your gallery or remove the current one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAvatarOptionsDialog = false
                        avatarPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Text("Change Photo")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            showAvatarOptionsDialog = false
                            viewModel.removeProfilePhoto()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Remove")
                    }
                    TextButton(onClick = { showAvatarOptionsDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    // Full-Screen Scannable Payment QR Dialog
    if (showFullQrDialog && hasPaymentQr) {
        Dialog(onDismissRequest = { showFullQrDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                tonalElevation = 0.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, RoyalGold, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Scan & Pay",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RoyalNavy
                        )
                        IconButton(
                            onClick = { showFullQrDialog = false },
                            modifier = Modifier.testTag("profile_qr_dialog_close")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close QR preview",
                                tint = RoyalNavy
                            )
                        }
                    }

                    val fullQrRequest = remember(profile.paymentQrPath) {
                        ImageRequest.Builder(context)
                            .data(File(profile.paymentQrPath))
                            .size(960)
                            .crossfade(120)
                            .build()
                    }
                    AsyncImage(
                        model = fullQrRequest,
                        contentDescription = "Full-screen Payment QR Code",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                    )

                    if (fullName.isNotBlank()) {
                        Text(
                            text = fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RoyalNavy
                        )
                    }

                    if (upiId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RoyalGoldLight,
                            modifier = Modifier.clickable {
                                copyToClipboard(context, "UPI ID", upiId.trim())
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = upiId.trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RoyalNavy
                                )
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy UPI ID",
                                    tint = RoyalGoldDark,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (paymentNote.isNotBlank()) {
                        Text(
                            text = paymentNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF475569),
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = {
                            ProfileMediaManager.shareQrImage(
                                context = context,
                                qrFilePath = profile.paymentQrPath,
                                displayName = fullName,
                                upiId = upiId
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalNavy,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share QR Code", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeroChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = RoyalGoldLight,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}
