package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AdminConfig
import com.example.data.TransactionRecord
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainContentScreen()
            }
        }
    }
}

@Composable
fun MainContentScreen(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val currentScreen = viewModel.currentScreen
    val config by viewModel.adminConfig.collectAsStateWithLifecycle()

    var showAttachDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            HeaderBar(
                currentScreen = currentScreen,
                onScreenChange = { viewModel.currentScreen = it },
                onReset = {
                    viewModel.resetConversation()
                    Toast.makeText(context, "Bote vao nofafana / Discussion réinitialisée !", Toast.LENGTH_SHORT).show()
                },
                config = config
            )
        }
    ) { innerPadding ->
        // Outer outer container supporting tablets and foldables
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isExpanded = maxWidth >= 840.dp

            if (isExpanded) {
                // Adaptive dual-panel show on widescreen displays
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1.1f)) {
                        ChatPanel(
                            viewModel = viewModel,
                            onAttachClick = { showAttachDialog = true }
                        )
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
                    Box(modifier = Modifier.weight(1.2f)) {
                        AdminPanel(viewModel = viewModel)
                    }
                }
            } else {
                // Single view switcher for compact screens
                Crossfade(targetState = currentScreen, label = "ScreenTransition") { screen ->
                    when (screen) {
                        AppScreen.CHAT -> ChatPanel(
                            viewModel = viewModel,
                            onAttachClick = { showAttachDialog = true }
                        )
                        AppScreen.ADMIN -> AdminPanel(viewModel = viewModel)
                    }
                }
            }
        }

        // Mock Capture Image Picker Dialog
        if (showAttachDialog) {
            CaptureMockDialog(
                onDismiss = { showAttachDialog = false },
                onSelectImage = { imageName ->
                    viewModel.attachScreenshotToFlow(imageName)
                    showAttachDialog = false
                    Toast.makeText(context, "Sary voaray: $imageName", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
}

@Composable
fun HeaderBar(
    currentScreen: AppScreen,
    onScreenChange: (AppScreen) -> Unit,
    onReset: () -> Unit,
    config: AdminConfig
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        modifier = Modifier.statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Logo & Name
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.OfflineBolt,
                        contentDescription = "Logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "EAGLE FANEVA PAGE",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.2.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(0xFF10B981), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Active Trading Desk",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Interactive Navigation Tabs
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = onReset,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restart Bot",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    TabButton(
                        label = "Eagle Chat 💬",
                        isSelected = currentScreen == AppScreen.CHAT,
                        onClick = { onScreenChange(AppScreen.CHAT) },
                        testTag = "chat_tab_button"
                    )

                    TabButton(
                        label = "Admin ⚙️",
                        isSelected = currentScreen == AppScreen.ADMIN,
                        onClick = { onScreenChange(AppScreen.ADMIN) },
                        testTag = "admin_tab_button"
                    )
                }
            }

            // Simple rate ticker banner on header
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cours USDT: 1 USDT = ${config.baseUsdtRate.toInt()} Ariary (<${config.thresholdUsdtAmount.toInt()} USDT) | ${config.lowCoursUsdtRate.toInt()} Ariary (>=${config.thresholdUsdtAmount.toInt()} USDT)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
fun TabButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = Modifier
            .height(36.dp)
            .testTag(testTag)
    ) {
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ==========================================
// =============== CLIENT CHAT PANEL ========
// ==========================================
@Composable
fun ChatPanel(
    viewModel: MainViewModel,
    onAttachClick: () -> Unit
) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var userTextEntry by remember { mutableStateOf("") }

    // Auto-scroll to bottom of chat whenever messages list expands
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Facebook Messenger like contact header
        BotHeaderContact()

        // Scalable List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(messages) { msg ->
                ChatBubbleRow(
                    message = msg,
                    onOptionClick = { option ->
                        viewModel.handleUserOptionSelection(option)
                    }
                )
            }
        }

        // Action Quick Options list if the bot is offering choices
        val lastMessage = messages.lastOrNull()
        if (lastMessage != null && lastMessage.isFromBot && lastMessage.options.isNotEmpty()) {
            InteractiveOptionsRow(
                options = lastMessage.options,
                onSelect = { option ->
                    viewModel.handleUserOptionSelection(option)
                }
            )
        }

        // Messenger-style Input Box at center/bottom
        ChatInputBar(
            value = userTextEntry,
            onValueChange = { userTextEntry = it },
            onSend = {
                if (userTextEntry.isNotBlank()) {
                    viewModel.handleUserText(userTextEntry)
                    userTextEntry = ""
                }
            },
            onAttachClick = onAttachClick
        )
    }
}

@Composable
fun BotHeaderContact() {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile Pic with active status dot
            Box {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SupportAgent,
                        contentDescription = "Bot avatar",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                // Online Dot
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(Color(0xFF10B981), CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .align(Alignment.BottomEnd)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "Eagle Faneva Bot 🤖",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Sanda & fifanakalozana mandeha hoazy",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun ChatBubbleRow(
    message: ChatMessage,
    onOptionClick: (String) -> Unit
) {
    val bubbleShape = if (message.isFromBot) {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    }

    val bubbleBgColor = if (message.isFromBot) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.primary
    }

    val textColor = if (message.isFromBot) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromBot) Arrangement.Start else Arrangement.End
    ) {
        if (message.isFromBot) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape)
                    .align(Alignment.Top),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Android,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 280.dp),
            horizontalAlignment = if (message.isFromBot) Alignment.Start else Alignment.End
        ) {
            // Text Core
            Box(
                modifier = Modifier
                    .clip(bubbleShape)
                    .background(bubbleBgColor)
                    .border(
                        width = 1.dp,
                        color = if (message.isFromBot) MaterialTheme.colorScheme.outline else Color.Transparent,
                        shape = bubbleShape
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message.text,
                    color = textColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }

            // Optional Attached Screenshot representation
            message.imagePath?.let { path ->
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                        .fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Uploaded proof",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "CAPTURE_PREUVE.PNG",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Laharana / Preuve voaray soa aman-tsara",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveOptionsRow(
    options: List<String>,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "MISAFIDIA DIHY: / CHOISIR :",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalGap = 8.dp,
            verticalGap = 8.dp
        ) {
            options.forEach { opt ->
                SuggestionChip(
                    onClick = { onSelect(opt) },
                    label = {
                        Text(
                            text = opt,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ),
                    border = SuggestionChipDefaults.suggestionChipBorder(
                        enabled = true,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.padding(2.dp)
                )
            }
        }
    }
}

@Composable
fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttachClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Camera/Picture upload trigger icon
            IconButton(
                onClick = onAttachClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Attach transaction proof image",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Rounded Input Box
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        text = "Soraty ny hafatrao eto...",
                        fontSize = 14.sp
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(max = 120.dp)
                    .testTag("message_input_field"),
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                    disabledContainerColor = MaterialTheme.colorScheme.background,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Send Button
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .clickable { onSend() }
                    .testTag("submit_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Drafitra fandefasana",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ==========================================
// =============== ADMIN PANEL CONTROLS =====
// ==========================================
@Composable
fun AdminPanel(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val config by viewModel.adminConfig.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val rNumbers by viewModel.registeredNumbers.collectAsStateWithLifecycle()

    var activeAdminTab by remember { mutableStateOf(0) } // 0: Transactions queue, 1: Configurations setup

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Tab switcher
        TabRow(
            selectedTabIndex = activeAdminTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = activeAdminTab == 0,
                onClick = { activeAdminTab = 0 },
                text = { Text("Demandes (${transactions.size}) 📋", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = activeAdminTab == 1,
                onClick = { activeAdminTab = 1 },
                text = { Text("Configuration System ⚙️", fontWeight = FontWeight.Bold) }
            )
        }

        when (activeAdminTab) {
            0 -> TransactionQueueView(
                transactions = transactions,
                registeredNumbers = rNumbers,
                onApprove = { viewModel.approveTransaction(it) },
                onReject = { viewModel.rejectTransaction(it) },
                onDelete = { viewModel.deleteTransaction(it) }
            )

            1 -> ConfigEditView(
                config = config,
                onSave = { rBase, thres, rLow, minA, maxA, limWarn, waN, devCSV, netCSV, mob, cryp ->
                    viewModel.updateAdminConfig(
                        baseRate = rBase,
                        threshold = thres,
                        discountRate = rLow,
                        minAmt = minA,
                        maxAmt = maxA,
                        limitWarn = limWarn,
                        waNumber = waN,
                        devisesCSV = devCSV,
                        networksCSV = netCSV,
                        mobilesString = mob,
                        cryptoAddrsString = cryp
                    )
                    Toast.makeText(context, "Mombamomba ny système voatahiry tsara!", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
fun TransactionQueueView(
    transactions: List<TransactionRecord>,
    registeredNumbers: List<com.example.data.RegisteredNumber>,
    onApprove: (TransactionRecord) -> Unit,
    onReject: (TransactionRecord) -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Fandinihana ireo fifanakalozana rehetra (Dépôt & Retrait)",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inbox,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Tsy misy fangatahana mbola nalefa.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(transactions) { tx ->
                    TransactionItemCard(
                        tx = tx,
                        onApprove = { onApprove(tx) },
                        onReject = { onReject(tx) },
                        onDelete = { onDelete(tx.id) }
                    )
                }
            }
        }

        // Mini log of Registered User Mobile numbers & Activation code so admin has perfect view
        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)
        Text(
            text = "Laharana voasoratra ao amin'ny Bot (${registeredNumbers.size})",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (registeredNumbers.isEmpty()) {
            Text(
                text = "Tsy misy laharana voasoratra mavitrika.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.height(100.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(registeredNumbers) { num ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${num.fullName} [${num.phoneNumber}]",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Email: ${num.email}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Text(
                            text = "Code: ${num.activationCode} (Mavitrika: ${num.isActivated})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionItemCard(
    tx: TransactionRecord,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (tx.status) {
        "APPROVED" -> Color(0xFF10B981)
        "REJECTED" -> Color(0xFFEF4444)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = if (tx.transactionType == "DEPOT") MaterialTheme.colorScheme.primary.copy(
                                    alpha = 0.1f
                                ) else Color(0xFFEEF2F6),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (tx.transactionType == "DEPOT") Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                            contentDescription = null,
                            tint = if (tx.transactionType == "DEPOT") MaterialTheme.colorScheme.primary else Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Atao ${tx.transactionType} (#${tx.id})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Sanda: ${tx.amountCrypto} ${tx.currency}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Batch status
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = tx.status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            // Divider
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline)

            // Details
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DetailRow(label = "Anarany mpanjifa:", value = tx.clientName)
                DetailRow(label = "Laharana fandefasana:", value = tx.clientPhone)
                DetailRow(label = "Email of reference:", value = tx.clientEmail)
                DetailRow(label = "Vola Ariary mifanaraka:", value = "${tx.amountMga.toInt()} Ariary")
                if (tx.transactionType == "DEPOT") {
                    DetailRow(label = "Blockchain address handraisany:", value = tx.clientWalletAddress)
                } else {
                    DetailRow(label = "Preuve d'envoi:", value = "Nampidirina (Capture)")
                    tx.proofImagePath?.let {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .padding(6.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "SARY: $it", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // CTA Payout / Controls
            if (tx.status == "PENDING") {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(width = 1.dp)
                    ) {
                        Text("Mandà (Reject)")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Text("Hamarina (Approve)")
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Fafana", tint = Color.Gray, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Fafana (Delete Log)", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 160.dp)
        )
    }
}

@Composable
fun ConfigEditView(
    config: AdminConfig,
    onSave: (Double, Double, Double, Double, Double, Double, String, String, String, String, String) -> Unit
) {
    var rateBase by remember { mutableStateOf(config.baseUsdtRate.toString()) }
    var thresholdUsdt by remember { mutableStateOf(config.thresholdUsdtAmount.toString()) }
    var rateDiscount by remember { mutableStateOf(config.lowCoursUsdtRate.toString()) }
    var minLimit by remember { mutableStateOf(config.minAmount.toString()) }
    var maxLimit by remember { mutableStateOf(config.maxAmount.toString()) }
    var limitWarning by remember { mutableStateOf(config.limitWarningAmount.toString()) }
    var waContact by remember { mutableStateOf(config.whatsappNumber) }
    var devisesCSV by remember { mutableStateOf(config.availableDevises) }
    var networksCSV by remember { mutableStateOf(config.availableWallets) }
    var mobilesPayout by remember { mutableStateOf(config.adminMobileMoneyAccounts) }
    var cryptoAddresses by remember { mutableStateOf(config.adminCryptoAddresses) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = "Eagle Faneva Settings Control ⚙️",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(text = "TETHER (USDT) TIERS PRICING:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateBase,
                        onValueChange = { rateBase = it },
                        label = { Text("Cours Normal (MGA)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = rateDiscount,
                        onValueChange = { rateDiscount = it },
                        label = { Text("Cours Remise (MGA)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = thresholdUsdt,
                    onValueChange = { thresholdUsdt = it },
                    label = { Text("Montant farafahakeliny hahazoana Course ambany (USDT)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            item {
                Text(text = "LIMITS & SUPPORT CONTROLS:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minLimit,
                        onValueChange = { minLimit = it },
                        label = { Text("Min Crypto") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = maxLimit,
                        onValueChange = { maxLimit = it },
                        label = { Text("Max Crypto") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = limitWarning,
                    onValueChange = { limitWarning = it },
                    label = { Text("Transaction Warning Limit (Crypto)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            item {
                OutlinedTextField(
                    value = waContact,
                    onValueChange = { waContact = it },
                    label = { Text("Laharana WhatsApp Service Client") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(text = "CURRENCIES & WALLETS (COMMA SEPARATED):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = devisesCSV,
                    onValueChange = { devisesCSV = it },
                    label = { Text("Available Crypto Coins (Devises)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = networksCSV,
                    onValueChange = { networksCSV = it },
                    label = { Text("Supported Blockchain Wallets/Networks") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(text = "MOBILE MONEY ACCOUNTS (FOR PAYMENTS DEPOSIT):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = mobilesPayout,
                    onValueChange = { mobilesPayout = it },
                    label = { Text("Laherana Mobile Money Mandray Vola") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }

            item {
                Text(text = "ADMIN BLOCKCHAIN DEPOSIT ADDRESSES:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = cryptoAddresses,
                    onValueChange = { cryptoAddresses = it },
                    label = { Text("Adiresy Crypto handraisan'ny Admin ny vola") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                val dbBase = rateBase.toDoubleOrNull() ?: 4600.0
                val dbThres = thresholdUsdt.toDoubleOrNull() ?: 50.0
                val dbDiscount = rateDiscount.toDoubleOrNull() ?: 4500.0
                val dbMin = minLimit.toDoubleOrNull() ?: 10.0
                val dbMax = maxLimit.toDoubleOrNull() ?: 2000.0
                val dbWarn = limitWarning.toDoubleOrNull() ?: 500.0
                onSave(
                    dbBase, dbThres, dbDiscount, dbMin, dbMax, dbWarn,
                    waContact, devisesCSV, networksCSV, mobilesPayout, cryptoAddresses
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Default.Save, contentDescription = "Tahirina")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tehirizina ny fanovana (Save Settings)", fontWeight = FontWeight.Bold)
        }
    }
}

// Dialog picker for simulation image file select
@Composable
fun CaptureMockDialog(
    onDismiss: () -> Unit,
    onSelectImage: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Lian de Capture simulation bank / mobile pays",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Safidio izay sary simulation preuvo tiana hanampiana eo amin'ny bokin'ny discussion:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))

                MockImageOption(
                    title = "Preuvre Dépôt Mvola #MV-8921",
                    descr = "Screenshot of receipt sending 450,000 MGA to Eagle Faneva",
                    onClick = { onSelectImage("mga_payout_mvola_receipt_8921.png") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                MockImageOption(
                    title = "Receipt USDT Blockchain TRC20",
                    descr = "Blockchain explorer hash proof sending 100 USDT to Admin wallet",
                    onClick = { onSelectImage("usdt_trc20_blockchain_transfer_proof.png") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                MockImageOption(
                    title = "Capture Orange Money Pay",
                    descr = "Receipt validation orange money transfer transaction reference OM-1123",
                    onClick = { onSelectImage("orange_money_pay_om_1123.png") }
                )

                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Hanafoana (Cancel)", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun MockImageOption(
    title: String,
    descr: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.InsertPhoto,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(text = descr, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
    }
}

// Custom flow grid representation for displaying buttons/chips elegantly wrapping over screen lines
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalGap: androidx.compose.ui.unit.Dp = 8.dp,
    verticalGap: androidx.compose.ui.unit.Dp = 8.dp,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        val layoutWidth = constraints.maxWidth
        val lines = mutableListOf<List<androidx.compose.ui.layout.Placeable>>()
        var currentLine = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var currentLineWidth = 0

        placeables.forEach { placeable ->
            val spacing = if (currentLine.isEmpty()) 0 else horizontalGap.roundToPx()
            if (currentLineWidth + spacing + placeable.width > layoutWidth && currentLine.isNotEmpty()) {
                lines.add(currentLine)
                currentLine = mutableListOf()
                currentLineWidth = 0
            }
            currentLine.add(placeable)
            currentLineWidth += if (currentLine.size == 1) placeable.width else spacing + placeable.width
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }

        var totalHeight = 0
        lines.forEachIndexed { index, line ->
            val maxLineHeight = line.maxOf { it.height }
            totalHeight += maxLineHeight
            if (index < lines.size - 1) {
                totalHeight += verticalGap.roundToPx()
            }
        }

        layout(layoutWidth, totalHeight) {
            var y = 0
            lines.forEach { line ->
                var x = 0
                val maxLineHeight = line.maxOf { it.height }
                line.forEach { placeable ->
                    placeable.placeRelative(x, y + (maxLineHeight - placeable.height) / 2)
                    x += placeable.width + horizontalGap.roundToPx()
                }
                y += maxLineHeight + verticalGap.roundToPx()
            }
        }
    }
}
