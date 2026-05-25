package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

// Chat message representation
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromBot: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val options: List<String> = emptyList(),
    val stageTag: String = ""
)

// Main screen states
enum class AppScreen {
    CHAT,
    ADMIN
}

// Bot conversion stages
enum class BotStage {
    LANGUAGE_SELECTION,
    ACTION_SELECTION,

    // DEPOT FLOW
    DEPOT_SELECT_CURRENCY,
    DEPOT_INPUT_AMOUNT,
    DEPOT_SELECT_NETWORK,
    DEPOT_INPUT_RECEIVE_ADDRESS,
    DEPOT_VERIFY_ADDRESS,
    DEPOT_SELECT_PHONE_PAYMENT,
    DEPOT_REGISTRATION_FORM_NAME,
    DEPOT_REGISTRATION_FORM_PHONE,
    DEPOT_REGISTRATION_FORM_EMAIL,
    DEPOT_REGISTRATION_VERIFY_CODE,
    DEPOT_SHOW_ADMIN_INSTRUCTIONS,
    DEPOT_WAITING,

    // RETRAIT FLOW
    RETRAIT_SELECT_CURRENCY,
    RETRAIT_SELECT_NETWORK,
    RETRAIT_INPUT_AMOUNT,
    RETRAIT_INPUT_RECIPIENT_PHONE,
    RETRAIT_SHOW_ADMIN_ADDRESS,
    RETRAIT_UPLOAD_SCREENSHOT,
    RETRAIT_WAITING
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = ExchangeRepository(database)

    // Current open screen (CHAT or ADMIN)
    var currentScreen by mutableStateOf(AppScreen.CHAT)

    // Admin configuration
    val adminConfig: StateFlow<AdminConfig> = repository.adminConfigFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AdminConfig()
        )

    // Client registered payment methods / numbers
    val registeredNumbers: StateFlow<List<RegisteredNumber>> = repository.allRegisteredNumbers
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // List of client transaction requests in the system
    val allTransactions: StateFlow<List<TransactionRecord>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Chat log state
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    // Bot discussion variables
    var currentLanguage by mutableStateOf("Malagasy") // "Malagasy", "Française", "English"
    var botStage by mutableStateOf(BotStage.LANGUAGE_SELECTION)

    // Temporary variables holding in-progress values
    var selectedType by mutableStateOf("") // "DEPOT" or "RETRAIT"
    var selectedCurrency by mutableStateOf("")
    var selectedNetwork by mutableStateOf("")
    var inputAmountCrypto by mutableStateOf(0.0)
    var calculatedAmountMga by mutableStateOf(0.0)
    var clientReceiveAddress by mutableStateOf("")
    var selectedPaymentPhone by mutableStateOf("")
    var clientPayoutRecipientPhone by mutableStateOf("")
    var uploadedProofImagePath by mutableStateOf<String?>(null)

    // Registration Temp
    var registerTempName by mutableStateOf("")
    var registerTempPhone by mutableStateOf("")
    var registerTempEmail by mutableStateOf("")
    var registerTempCode by mutableStateOf("")
    var generatedActivationCode by mutableStateOf("")

    init {
        // Trigger initial welcome messages
        initiateWelcome()
        // Ensure configuration is pre-populated in database asynchronously
        viewModelScope.launch {
            repository.getOrInitializeConfig()
        }
    }

    private fun initiateWelcome() {
        _chatMessages.value = listOf(
            ChatMessage(
                text = "Salama tompoko! Tongasoa eto amin'ny EAGLE FANEVA PAGE.\nBonjour! Bienvenue chez EAGLE FANEVA PAGE.\nHello! Welcome to EAGLE FANEVA PAGE.",
                isFromBot = true
            ),
            ChatMessage(
                text = "Safidio ny fiteny tianao hampiasaina:\nVeuillez choisir la langue que vous préférez utiliser:\nPlease select your preferred language:",
                isFromBot = true,
                options = listOf("🇲🇬 Malagasy", "🇫🇷 Française", "🇬🇧 English"),
                stageTag = "LANGUAGE"
            )
        )
    }

    // Reset bot conversation state
    fun resetConversation() {
        botStage = BotStage.LANGUAGE_SELECTION
        selectedType = ""
        selectedCurrency = ""
        selectedNetwork = ""
        inputAmountCrypto = 0.0
        calculatedAmountMga = 0.0
        clientReceiveAddress = ""
        selectedPaymentPhone = ""
        clientPayoutRecipientPhone = ""
        uploadedProofImagePath = null
        registerTempName = ""
        registerTempPhone = ""
        registerTempEmail = ""
        registerTempCode = ""
        generatedActivationCode = ""
        initiateWelcome()
    }

    fun handleUserText(text: String) {
        if (text.trim().isEmpty()) return

        // Add client message
        appendMessage(ChatMessage(text = text, isFromBot = false))

        // State Machine execution
        processResponse(text)
    }

    fun handleUserOptionSelection(option: String) {
        // Add client choice message
        appendMessage(ChatMessage(text = option, isFromBot = false))

        // State Machine execution
        processResponse(option)
    }

    private fun appendMessage(msg: ChatMessage) {
        _chatMessages.update { it + msg }
    }

    // Bot intelligence parsing & State Transitions
    private fun processResponse(userInput: String) {
        viewModelScope.launch {
            val config = adminConfig.value

            when (botStage) {
                BotStage.LANGUAGE_SELECTION -> {
                    currentLanguage = when {
                        userInput.contains("Malagasy") -> "Malagasy"
                        userInput.contains("Française") -> "Française"
                        userInput.contains("English") -> "English"
                        else -> "Malagasy"
                    }

                    // Bot stage transition -> Ask action
                    botStage = BotStage.ACTION_SELECTION
                    val botPrompt = translate(
                        mg = "Inona no tianao hatao androany?",
                        fr = "Que souhaitez-vous faire aujourd'hui ?",
                        en = "What would you like to do today?"
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true,
                            options = listOf(
                                translate("Dépôt (Vidio Crypto)", "Dépôt (Acheter)", "Deposit (Buy Crypto)"),
                                translate("Retrait (Amidio Crypto)", "Retrait (Vendre)", "Withdrawal (Sell Crypto)")
                            )
                        )
                    )
                }

                BotStage.ACTION_SELECTION -> {
                    if (userInput.contains("Dépôt") || userInput.contains("Deposit") || userInput.contains("depot") || userInput.contains("Acheter")) {
                        selectedType = "DEPOT"
                        botStage = BotStage.DEPOT_SELECT_CURRENCY

                        val coinsList = config.availableDevises.split(",")
                        val botPrompt = translate(
                            mg = "Inona ny sanda tianao ho vidiana? Tsindrio ny bokotra mifanaraka aminy:",
                            fr = "Qu'aimeriez-vous acheter ? Cliquez sur le bouton correspondant :",
                            en = "What cryptocurrency would you like to buy? Click the corresponding button:"
                        )
                        appendMessage(
                            ChatMessage(
                                text = botPrompt,
                                isFromBot = true,
                                options = coinsList
                            )
                        )
                    } else {
                        selectedType = "RETRAIT"
                        botStage = BotStage.RETRAIT_SELECT_CURRENCY

                        val coinsList = config.availableDevises.split(",")
                        val botPrompt = translate(
                            mg = "Misafidiana ny sanda cryptocurrency tianao hamidy (Retrait):",
                            fr = "Veuillez sélectionner la cryptomonnaie que vous souhaitez vendre (Retrait) :",
                            en = "Please select the cryptocurrency you wish to sell (Withdrawal):"
                        )
                        appendMessage(
                            ChatMessage(
                                text = botPrompt,
                                isFromBot = true,
                                options = coinsList
                            )
                        )
                    }
                }

                // ============= DEPOT FLOW =============
                BotStage.DEPOT_SELECT_CURRENCY -> {
                    selectedCurrency = userInput.trim()
                    botStage = BotStage.DEPOT_INPUT_AMOUNT

                    // Present course pricing for Tether / Selected Coin
                    val rateInfo = if (selectedCurrency.uppercase() == "USDT") {
                        translate(
                            mg = "📈 Cours Tether (USDT):\n- Sanda tsotra: 1 USDT = ${config.baseUsdtRate.toInt()} Ariary\n- Vidin'ny ambany indrindra (manomboka amin'ny ${config.thresholdUsdtAmount.toInt()} USDT): 1 USDT = ${config.lowCoursUsdtRate.toInt()} Ariary.\n(Mihena ny cours arakaraka ny habetsaky ny vidianao).",
                            fr = "📈 Tarifs Tether (USDT) :\n- Cours normal : 1 USDT = ${config.baseUsdtRate.toInt()} Ariary\n- Cours préférentiel (à partir de ${config.thresholdUsdtAmount.toInt()} USDT) : 1 USDT = ${config.lowCoursUsdtRate.toInt()} Ariary.\n(Le tarif diminue plus la quantité achetée augmente).",
                            en = "📈 Tether (USDT) Rates:\n- Standard rate: 1 USDT = ${config.baseUsdtRate.toInt()} MGA\n- Premium rate (from ${config.thresholdUsdtAmount.toInt()} USDT): 1 USDT = ${config.lowCoursUsdtRate.toInt()} MGA.\n(The price scales favorably based on higher quantities)."
                        )
                    } else {
                        translate(
                            mg = "📈 Sanda mifanaraka amin'i $selectedCurrency :\n- Sanda tsotra: 1 $selectedCurrency = ${config.baseUsdtRate.toInt()} Ariary equivalent.",
                            fr = "📈 Tarif appliqué pour $selectedCurrency :\n- Cours standard : 1 $selectedCurrency = ${config.baseUsdtRate.toInt()} Ariary éq.",
                            en = "📈 Applied rate for $selectedCurrency:\n- Standard rate: 1 $selectedCurrency = ${config.baseUsdtRate.toInt()} Ariary eq."
                        )
                    }

                    val limitInfo = translate(
                        mg = "\n\nℹ️ Fetra mifanaraka amin'ny fifanakalozana:\n- Farafahakeliny (Minimum): ${config.minAmount} $selectedCurrency\n- Farafahabetsany (Maximum): ${config.maxAmount} $selectedCurrency\n- Limit lehibe indrindra: ${config.limitWarningAmount} $selectedCurrency (Raha hanao mihoatra an'io ianao, tsindrio ny Service Client na WA: ${config.whatsappNumber})",
                        fr = "\n\nℹ️ Limites de transaction autorisées :\n- Minimum : ${config.minAmount} $selectedCurrency\n- Maximum : ${config.maxAmount} $selectedCurrency\n- Limite transactionnelle : ${config.limitWarningAmount} $selectedCurrency (Pour dépasser cette limite, contactez le Service Client ou WA : ${config.whatsappNumber})",
                        en = "\n\nℹ️ Allowed transaction limits:\n- Minimum: ${config.minAmount} $selectedCurrency\n- Maximum: ${config.maxAmount} $selectedCurrency\n- Maximum limit warning: ${config.limitWarningAmount} $selectedCurrency (To transact above this limit, please coordinate with Customer support or WA: ${config.whatsappNumber})"
                    )

                    val question = translate(
                        mg = "\n\n🌠 Firy $selectedCurrency no ilainao? (Soraty ny isa eo amin'ny chat pin-board):",
                        fr = "\n\n🌠 De combien d'USDT/$selectedCurrency avez-vous besoin ? (Veuillez saisir le montant dans le chat) :",
                        en = "\n\n🌠 How many $selectedCurrency do you need? (Please type the number below):"
                    )

                    appendMessage(
                        ChatMessage(
                            text = rateInfo + limitInfo + question,
                            isFromBot = true
                        )
                    )
                }

                BotStage.DEPOT_INPUT_AMOUNT -> {
                    val amtDouble = userInput.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
                    if (amtDouble == null || amtDouble <= 0) {
                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "❌ Tsy mety io isa io. Mba ampidiro tsara indray ilay montant (ohatra: 100):",
                                    fr = "❌ Montant invalide. Veuillez saisir un nombre correct (ex: 100) :",
                                    en = "❌ Invalid format. Please enter a valid number (e.g. 100):"
                                ),
                                isFromBot = true
                            )
                        )
                        return@launch
                    }

                    // Limits validation
                    if (amtDouble < config.minAmount) {
                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "❌ Ambany loatra io montant io! Ny kely indrindra azonao vidiana dia ${config.minAmount} $selectedCurrency. Mba soraty montany hafa:",
                                    fr = "❌ Le montant est inférieur au minimum ! Le montant minimum autorisé est ${config.minAmount} $selectedCurrency. Saisissez une autre valeur :",
                                    en = "❌ Amount too low! The absolute minimum is ${config.minAmount} $selectedCurrency. Please specify a higher amount:"
                                ),
                                isFromBot = true
                            )
                        )
                        return@launch
                    }

                    if (amtDouble > config.maxAmount) {
                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "❌ Mihoatra ny fetra lehibe indrindra io! Ny farafahabe azonao vidiana dia ${config.maxAmount} $selectedCurrency. Mba soraty montany mifanaraka aminy:",
                                    fr = "❌ Montant trop élevé ! Le maximum autorisé est ${config.maxAmount} $selectedCurrency. Entrez une valeur adaptée :",
                                    en = "❌ This exceeds the maximum standard allowance of ${config.maxAmount} $selectedCurrency. Please fill in an conforming limit:"
                                ),
                                isFromBot = true
                            )
                        )
                        return@launch
                    }

                    // Exceed limit warning
                    if (amtDouble > config.limitWarningAmount) {
                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "⭕ FAMPITANDREMANA: Ny fifanakalozana mihoatra ny ${config.limitWarningAmount} $selectedCurrency dia mila fifandraisana mivantana amin'ny Service Client (Whatsapp: ${config.whatsappNumber}) mba ho azo antoka tsara. Manasa anao ihany koa hanantona anay.",
                                    fr = "⭕ ATTENTION : Les transactions supérieures à ${config.limitWarningAmount} $selectedCurrency nécessitent une assistance personnalisée de notre Service Client (WhatsApp : ${config.whatsappNumber}). Nous vous invitons également à nous contacter.",
                                    en = "⭕ WARNING: Transactions exceeding ${config.limitWarningAmount} $selectedCurrency must be verified manually by our Support desk (WhatsApp: ${config.whatsappNumber}). You are welcome to contact us anytime."
                                ),
                                isFromBot = true
                            )
                        )
                    }

                    inputAmountCrypto = amtDouble

                    // Calculate total value in MGA (Ariary)
                    val rateUsed = if (selectedCurrency.uppercase() == "USDT" && amtDouble >= config.thresholdUsdtAmount) {
                        config.lowCoursUsdtRate
                    } else {
                        config.baseUsdtRate
                    }
                    calculatedAmountMga = amtDouble * rateUsed

                    botStage = BotStage.DEPOT_SELECT_NETWORK
                    val networks = config.availableWallets.split(",")
                    val botPrompt = translate(
                        mg = "Ny vola halefanao dia: ${calculatedAmountMga.toInt()} Ariary (Sanda nahazoanao azy: 1 $selectedCurrency = ${rateUsed.toInt()} Ariary).\n\nInona ny portefeuille / network hampiasainao hahazoana ny vola?",
                        fr = "Le coût total à payer est de : ${calculatedAmountMga.toInt()} Ariary (Taux appliqué : 1 $selectedCurrency = ${rateUsed.toInt()} Ariary).\n\nQuel réseau de transfert (wallet network) allez-vous spécifier pour la réception ?",
                        en = "The total local currency cost is: ${calculatedAmountMga.toInt()} MGA (Calculated rate: 1 $selectedCurrency = ${rateUsed.toInt()} MGA).\n\nWhat wallet network / type will you use to receive the funds?"
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true,
                            options = networks
                        )
                    )
                }

                BotStage.DEPOT_SELECT_NETWORK -> {
                    selectedNetwork = userInput.trim()
                    botStage = BotStage.DEPOT_INPUT_RECEIVE_ADDRESS

                    val botPrompt = translate(
                        mg = "Mangataka ny adresse de dépôt (Crypto wallet receive address) handefasay ny volanao. Mba soraty mivantana eto:",
                        fr = "Veuillez insérer l'adresse de dépôt (votre adresse blockchain publique) où vous allez recevoir vos crypto-monnaies :",
                        en = "Please send your crypto receiving blockchain address below to register transfer destination:"
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true
                        )
                    )
                }

                BotStage.DEPOT_INPUT_RECEIVE_ADDRESS -> {
                    clientReceiveAddress = userInput.trim()
                    botStage = BotStage.DEPOT_VERIFY_ADDRESS

                    val verifyText = translate(
                        mg = "⚠️ Hamarino tsara io adresse io tompoko: \"$clientReceiveAddress\"\nMety ve izany sa hovaina?",
                        fr = "⚠️ Veuillez vérifier scrupuleusement cette adresse de dépôt : \"$clientReceiveAddress\"\nEst-elle correcte ou préférez-vous la modifier ?",
                        en = "⚠️ Please thoroughly verify your destination address: \"$clientReceiveAddress\"\nIs it correct or do you wish to modify it?"
                    )
                    appendMessage(
                        ChatMessage(
                            text = verifyText,
                            isFromBot = true,
                            options = listOf(
                                translate("Eny tompoko (Marina)", "Oui marié (Correct)", "Yes, it is correct"),
                                translate("Hanova adresse", "Modifier l'adresse", "Change address")
                            )
                        )
                    )
                }

                BotStage.DEPOT_VERIFY_ADDRESS -> {
                    if (userInput.contains("Hanova") || userInput.contains("Modifier") || userInput.contains("Change")) {
                        // Go back to address input
                        botStage = BotStage.DEPOT_INPUT_RECEIVE_ADDRESS
                        val changeText = translate(
                            mg = "Soraty indray ary ny adresse vaovao mety tsara:",
                            fr = "Veuillez saisir à nouveau l'adresse de dépôt correcte :",
                            en = "Please enter the updated destination wallet address:"
                        )
                        appendMessage(
                            ChatMessage(
                                text = changeText,
                                isFromBot = true
                            )
                        )
                    } else {
                        // Correctly verified wallet address -> Select registered number
                        goToPhoneSelectionStage()
                    }
                }

                BotStage.DEPOT_SELECT_PHONE_PAYMENT -> {
                    if (userInput.contains("Hampiditra") || userInput.contains("Nouveau") || userInput.contains("Add New") || userInput.contains("+")) {
                        // Start standard user sign up flow inside bot chat log
                        botStage = BotStage.DEPOT_REGISTRATION_FORM_NAME
                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "📝 Fampidirana laharana vaovao (Misy dingana Activation email).\nFarafahakeliny afaka mampitombo mihoatran'ny 3 ianao.\nDingana 1: Soraty ny anaranao feno (Full Name):",
                                    fr = "📝 Enregistrement d'un nouveau numéro (Étape d'activation e-mail requise).\nVous pouvez en ajouter plus de 3 différents.\nÉtape 1 : Saisissez votre Nom complet :",
                                    en = "📝 Registering new mobile payout details (Email confirmation required).\nYou can save more than 3 numbers.\nStep 1: Enter your Full Name:"
                                ),
                                isFromBot = true
                            )
                        )
                    } else {
                        // Selected an existing phone number!
                        val phoneOnly = userInput.replace(Regex("[^0-9+]"), "")
                        val match = registeredNumbers.value.firstOrNull { it.phoneNumber == phoneOnly || userInput.contains(it.phoneNumber) }
                        if (match != null) {
                            selectedPaymentPhone = match.phoneNumber
                            showAdminPaymentAccounts()
                        } else {
                            // If user typed some number, check if it exists or process registration
                            val possiblePhone = userInput.replace(Regex("[^0-9]"), "")
                            if (possiblePhone.length >= 8) {
                                // Assume they want to register it or we check if matches
                                selectedPaymentPhone = userInput
                                showAdminPaymentAccounts()
                            } else {
                                appendMessage(
                                    ChatMessage(
                                        text = translate(
                                            mg = "Safidio amin'ireto bokotra mifanaraka aminy ireto na tsindrio ny '+' mba hanampiana:",
                                            fr = "Veuillez choisir parmi les boutons ci-dessous ou cliquez sur + pour créer :",
                                            en = "Please click from listed options or add (+):"
                                        ),
                                        isFromBot = true
                                    )
                                )
                            }
                        }
                    }
                }

                // REGISTRATION FORM SUB-STEPS FOR BOT INTERACT
                BotStage.DEPOT_REGISTRATION_FORM_NAME -> {
                    registerTempName = userInput.trim()
                    botStage = BotStage.DEPOT_REGISTRATION_FORM_PHONE
                    appendMessage(
                        ChatMessage(
                            text = translate(
                                mg = "Dingana 2: Soraty ny laharana finday vaovao (Ex: 034 12 345 67):",
                                fr = "Étape 2 : Saisissez votre Numéro de téléphone portable (Ex: 0341234567) :",
                                en = "Step 2: Enter your Mobile Phone Number (e.g., 0341234567):"
                            ),
                            isFromBot = true
                        )
                    )
                }

                BotStage.DEPOT_REGISTRATION_FORM_PHONE -> {
                    registerTempPhone = userInput.replace(Regex("[^0-9+]"), "").trim()
                    botStage = BotStage.DEPOT_REGISTRATION_FORM_EMAIL
                    appendMessage(
                        ChatMessage(
                            text = translate(
                                mg = "Dingana 3: Soraty ny adiresy Email-nao mba handefasana ny rohy na code d'activation:",
                                fr = "Étape 3 : Saisissez votre adresse Email afin d'envoyer le code d'activation :",
                                en = "Step 3: Enter your Email Address to receive the activation code:"
                            ),
                            isFromBot = true
                        )
                    )
                }

                BotStage.DEPOT_REGISTRATION_FORM_EMAIL -> {
                    registerTempEmail = userInput.trim()
                    // Generate a nice random code
                    generatedActivationCode = (100000..999999).random().toString()

                    // Transition to code verification
                    botStage = BotStage.DEPOT_REGISTRATION_VERIFY_CODE

                    val botActivationAlert = translate(
                        mg = "📬 Handefa mailaka any amin'i <$registerTempEmail> izahay misy ny lien d'activation...\n\n(Simulation Bot) Nalefa soa aman-tsara! Ny ID/Code d'activation-nao mavitrika dia : $generatedActivationCode\n\nMba soraty mivantana eto ilay code d'activation mba handehanan'ny validation :",
                        fr = "📬 Nous envoyons un e-mail d'activation à <$registerTempEmail>...\n\n(Simulateur Bot) Envoyé avec succès ! Votre code d'activation est : $generatedActivationCode\n\nVeuillez saisir ce code d'activation ci-dessous pour valider l'enregistrement :",
                        en = "📬 An activation link/code is dispatched to <$registerTempEmail>...\n\n(Bot Simulator) Verification message sent! Your Activation/Code is: $generatedActivationCode\n\nPlease enter the activation code here to proceed:"
                    )
                    appendMessage(
                        ChatMessage(
                            text = botActivationAlert,
                            isFromBot = true
                        )
                    )
                }

                BotStage.DEPOT_REGISTRATION_VERIFY_CODE -> {
                    if (userInput.trim() == generatedActivationCode || userInput.contains(generatedActivationCode)) {
                        // Code is correct! Store in database
                        val newNumObj = RegisteredNumber(
                            fullName = registerTempName,
                            phoneNumber = registerTempPhone,
                            email = registerTempEmail,
                            activationCode = generatedActivationCode,
                            isActivated = true
                        )

                        repository.registerNumber(newNumObj)

                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "✅ Arahabaina! Tafiditra sy mavitrika soa aman-tsara ny laharana vaovao : $registerTempPhone.\nLoharano azo ampiasaina izao.",
                                    fr = "✅ Félicitations ! Votre nouveau numéro $registerTempPhone a été activé et associé à votre profil.",
                                    en = "✅ Success! Your new mobile payout profile ($registerTempPhone) is activated and verified."
                                ),
                                isFromBot = true
                            )
                        )

                        // Select this phone number automatically
                        selectedPaymentPhone = registerTempPhone
                        showAdminPaymentAccounts()
                    } else {
                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "❌ Diso ny code d'activation nampidirinao. Mba andramo soratana indray ilay code marina ($generatedActivationCode) :",
                                    fr = "❌ Code incorrect. Veuillez réessayer de saisir le bon code ($generatedActivationCode) :",
                                    en = "❌ Invalid activation code. Please enter the correct code ($generatedActivationCode) to continue:"
                                ),
                                isFromBot = true
                            )
                        )
                    }
                }

                BotStage.DEPOT_SHOW_ADMIN_INSTRUCTIONS -> {
                    // Create transaction in in-memory / database
                    botStage = BotStage.DEPOT_WAITING

                    val recordId = repository.createTransaction(
                        TransactionRecord(
                            transactionType = "DEPOT",
                            clientName = registerTempName.ifEmpty { "Client" },
                            clientPhone = selectedPaymentPhone,
                            clientEmail = registerTempEmail.ifEmpty { "client@example.com" },
                            currency = selectedCurrency,
                            network = selectedNetwork,
                            amountCrypto = inputAmountCrypto,
                            amountMga = calculatedAmountMga,
                            clientWalletAddress = clientReceiveAddress,
                            adminPayoutNumberUsed = config.adminMobileMoneyAccounts.substringBefore(";"),
                            clientPhoneRegisteredInBot = selectedPaymentPhone,
                            status = "PENDING"
                        )
                    )

                    val loadingMsg = translate(
                        mg = "🕒 Nanomboka ny dingana fanaovana dépôt!\nSanda reference transaction : #DEP-${recordId}\n\nRehefa avy mandefa ny vola araka ny laharana nomena eo ambony ianao, dia mahereza miandry hatramin'ny 15 minitra hanamarinanay izany amin'ny alalan'ny Admin ary handefasana ny crypto any amin'ny adiresinao.\n\nMankasitraka indrindra tompoko!",
                        fr = "🕒 Transaction de dépôt initiée avec succès !\nRéférence de transaction : #DEP-${recordId}\n\nUne fois que vous avez expédié l'argent vers le compte ci-dessus, veuillez patienter jusqu'à 15 minutes pour que notre Administration valide votre dépôt et débloque vos crypto-monnaies.\n\nMerci pour votre confiance !",
                        en = "🕒 Deposit transaction created successfully!\nTransaction ID: #DEP-${recordId}\n\nOnce you have sent the local money block to our account shown above, please allow up to 15 minutes for our operations desk to verify payment and release your crypto assets.\n\nThank you for choosing eagle faneva!"
                    )

                    appendMessage(
                        ChatMessage(
                            text = loadingMsg,
                            isFromBot = true,
                            options = listOf(translate("Manao Dépôt vaovao", "Nouveau Dépôt", "New Deposit"), translate("Miverina eo amin'ny fandraisana", "Retour au début", "Back to start"))
                        )
                    )
                }

                BotStage.DEPOT_WAITING -> {
                    // Reset or go back
                    resetConversation()
                }

                // ============= RETRAIT FLOW =============
                BotStage.RETRAIT_SELECT_CURRENCY -> {
                    selectedCurrency = userInput.trim()
                    botStage = BotStage.RETRAIT_SELECT_NETWORK

                    val networks = config.availableWallets.split(",")
                    val botPrompt = translate(
                        mg = "Inona ny network / réseau blockchain handefasanao an'ilay $selectedCurrency (Retrait) ?",
                        fr = "Quel réseau blockchain (network) allez-vous utiliser pour envoyer le/la $selectedCurrency ?",
                        en = "Which blockchain network will you use to transfer $selectedCurrency ?"
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true,
                            options = networks
                        )
                    )
                }

                BotStage.RETRAIT_SELECT_NETWORK -> {
                    selectedNetwork = userInput.trim()
                    botStage = BotStage.RETRAIT_INPUT_AMOUNT

                    val limitInfo = translate(
                        mg = "Farafahakeliny azonao amidy: ${config.minAmount} $selectedCurrency\nFarafahabetsany: ${config.maxAmount} $selectedCurrency.",
                        fr = "Transaction minimum : ${config.minAmount} $selectedCurrency\nTransaction maximum : ${config.maxAmount} $selectedCurrency.",
                        en = "Transaction minimum: ${config.minAmount} $selectedCurrency\nTransaction maximum: ${config.maxAmount} $selectedCurrency."
                    )

                    val botPrompt = translate(
                        mg = "$limitInfo\n\nFiry $selectedCurrency no tianao hamidy (Retrait)? Ampidiro ny montant mivantana eto:",
                        fr = "$limitInfo\n\nCombien de $selectedCurrency de retrait souhaitez-vous échanger ? Saisissez le montant :",
                        en = "$limitInfo\n\nHow much $selectedCurrency would you like to sell? Enter the amount here:"
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true
                        )
                    )
                }

                BotStage.RETRAIT_INPUT_AMOUNT -> {
                    val amtDouble = userInput.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
                    if (amtDouble == null || amtDouble <= 0) {
                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "❌ Tsy mety io isa fampidirana io. Mba andramo soratana tsara indray ilay montant (ohatra: 50):",
                                    fr = "❌ Saisie non numérique. Veuillez entrer une valeur valide (ex: 50) :",
                                    en = "❌ Invalid format. Please key in a true conversion numeric value (e.g. 50):"
                                ),
                                isFromBot = true
                            )
                        )
                        return@launch
                    }

                    if (amtDouble < config.minAmount || amtDouble > config.maxAmount) {
                        appendMessage(
                            ChatMessage(
                                text = translate(
                                    mg = "❌ Mihoatra ny fetra! Tokony ho eo anelanelan'ny ${config.minAmount} sy ${config.maxAmount} $selectedCurrency. Soratano montant hafa indray:",
                                    fr = "❌ Hors limites ! Le montant doit être compris entre ${config.minAmount} et ${config.maxAmount} $selectedCurrency. Saisissez à nouveau :",
                                    en = "❌ Out of bounds! Value must run between ${config.minAmount} and ${config.maxAmount} $selectedCurrency. Try again:"
                                ),
                                isFromBot = true
                            )
                        )
                        return@launch
                    }

                    inputAmountCrypto = amtDouble
                    // Retrait payouts can use standard conversion too
                    val rateUsed = config.lowCoursUsdtRate // standard retrait gets the admin rate
                    calculatedAmountMga = amtDouble * rateUsed

                    botStage = BotStage.RETRAIT_INPUT_RECIPIENT_PHONE
                    val botPrompt = translate(
                        mg = "Hahazo sanda ${calculatedAmountMga.toInt()} Ariary ianao.\n\nMangataka ny laharana finday handraisana ny volanao (Mvola, Orange Money na Airtel Money, misy anarana feno ihany koa) :",
                        fr = "Vous recevrez une somme nette de : ${calculatedAmountMga.toInt()} Ariary.\n\nQuelle est l'adresse / le numéro mobile money destinataire pour recevoir vos Ariary (Veuillez indiquer le réseau, le numéro, et le Nom complet) ?",
                        en = "You will receive a total sum of: ${calculatedAmountMga.toInt()} MGA.\n\nPlease enter the mobile payment phone number and network details to receive your Ariary cash (Provide network, number, and complete name):"
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true
                        )
                    )
                }

                BotStage.RETRAIT_INPUT_RECIPIENT_PHONE -> {
                    clientPayoutRecipientPhone = userInput.trim()
                    botStage = BotStage.RETRAIT_SHOW_ADMIN_ADDRESS

                    // Search corresponding address from admin addresses
                    val adminAddresses = config.adminCryptoAddresses
                    val botPrompt = translate(
                        mg = "Mankasitraka! Mba andefaso crypto mitentina $inputAmountCrypto $selectedCurrency ($selectedNetwork) any amin'ny adiresy blockchain-nay eto ambany :\n\n📍 \"$adminAddresses\"\n\nRehefa vita ny fandefasana, tsindrio ilay safidy eo ambany mba hampidirana an'ilay Screenshot na Capture de preuvo.",
                        fr = "Merci ! Veuillez envoyer exactement $inputAmountCrypto $selectedCurrency ($selectedNetwork) à notre adresse blockchain ci-dessous :\n\n📍 \"$adminAddresses\"\n\nUne fois le transfert effectué, veuillez cliquer sur le choix correspondant pour joindre votre capture d'écran / reçu de paiement.",
                        en = "Awesome! Please send precisely $inputAmountCrypto $selectedCurrency ($selectedNetwork) to our receiving blockchain deposit address here:\n\n📍 \"$adminAddresses\"\n\nOnce completed, select the button below or attach your payment capture receipt image."
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true,
                            options = listOf(translate("Hampiditra Capture de Preuve 📷", "Joindre la Capture de preuve 📷", "Attach Proof Screenshot 📷"))
                        )
                    )
                }

                BotStage.RETRAIT_SHOW_ADMIN_ADDRESS -> {
                    botStage = BotStage.RETRAIT_UPLOAD_SCREENSHOT
                    val botPrompt = translate(
                        mg = "Afaka mampiasa ilay faritra fampidirana sary (image/screenshot attachment icon) eo amin'ny discussion ianao, na soraty hoe 'Vita' rehefa mampiditra preuvo.",
                        fr = "Veuillez joindre la photo de preuve en cliquant sur l'icône appareil photo du chat, ou tapez 'Fait' après validation.",
                        en = "Please select the attach icon to choose a proof picture, or enter 'Done' when done."
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true
                        )
                    )
                }

                BotStage.RETRAIT_UPLOAD_SCREENSHOT -> {
                    botStage = BotStage.RETRAIT_WAITING

                    // Register transaction record in database
                    val recordId = repository.createTransaction(
                        TransactionRecord(
                            transactionType = "RETRAIT",
                            clientName = "Client Retrait",
                            clientPhone = clientPayoutRecipientPhone,
                            clientEmail = "retrait@example.com",
                            currency = selectedCurrency,
                            network = selectedNetwork,
                            amountCrypto = inputAmountCrypto,
                            amountMga = calculatedAmountMga,
                            clientWalletAddress = "",
                            adminPayoutNumberUsed = clientPayoutRecipientPhone,
                            clientPhoneRegisteredInBot = clientPayoutRecipientPhone,
                            status = "PENDING",
                            proofImagePath = uploadedProofImagePath ?: "mock_screenshot_upload.png"
                        )
                    )

                    val botPrompt = translate(
                        mg = "✅ Voaray ny fangatahana retrait-nao! Transaction Ref: #RET-${recordId}.\n\nMba mahereza miandry hatramin'ny 15 minitra mba hanaovanay verification ary handefasana ny Ariary mivantana any amin'ny laharan'ny findainao: $clientPayoutRecipientPhone.\n\nMisaotra tamin'ny fiaraha-miasa tompoko!",
                        fr = "✅ Retrait enregistré avec succès ! Transaction Ref : #RET-${recordId}.\n\nNous allons auditer votre virement. Veuillez patienter environ 15 minutes, l'ariary sera crédité sur votre numéro : $clientPayoutRecipientPhone.\n\nMerci infiniment !",
                        en = "✅ Withdrawal request created successfully! Reference: #RET-${recordId}.\n\nPlease grant our administrators 15 minutes to inspect the blockchain block. Upon verification, the Ariary sum will be disbursed to your phone: $clientPayoutRecipientPhone.\n\nThank you for transacting!"
                    )
                    appendMessage(
                        ChatMessage(
                            text = botPrompt,
                            isFromBot = true,
                            options = listOf(translate("Miverina eo amin'ny fandraisana", "Retour au début", "Go to Home"))
                        )
                    )
                }

                BotStage.RETRAIT_WAITING -> {
                    resetConversation()
                }
            }
        }
    }

    private fun goToPhoneSelectionStage() {
        botStage = BotStage.DEPOT_SELECT_PHONE_PAYMENT

        // Gather all saved ones
        val saved = registeredNumbers.value.filter { it.isActivated }
        val options = mutableListOf<String>()
        saved.forEach {
            options.add("${it.fullName} (${it.phoneNumber})")
        }
        options.add(translate("➕ Hampiditra laharana finday vaovao", "➕ Enregistrer un nouveau numéro", "➕ Add new payment number"))

        val botPrompt = translate(
            mg = "Manasa anao hisafidy ny laharana finday handefasanao ny vola (Mvola / Orange Money / Airtel Money):\n(Azonao ampidirina maromaro ny laharana ao ho anao)",
            fr = "Veuillez sélectionner le numéro de téléphone mobile money que vous utiliserez pour envoyer les Ariary :\n(Vous pouvez stocker autant de numéros que souhaité)",
            en = "Please select which of your saved mobile money phone numbers you will use to send payment:\n(You can register and maintain multiple phone payout references)"
        )

        appendMessage(
            ChatMessage(
                text = botPrompt,
                isFromBot = true,
                options = options
            )
        )
    }

    private fun showAdminPaymentAccounts() {
        botStage = BotStage.DEPOT_SHOW_ADMIN_INSTRUCTIONS
        val config = adminConfig.value

        val displayInfo = translate(
            mg = "Asehony système eto ny laharan'i Admin mifanaraka amin'izany mba handefasanao an'ilay vola mitentina ${calculatedAmountMga.toInt()} Ariary :\n\n👤 Konti Laharana Handefasana (Admin Pay):\n\n\"${config.adminMobileMoneyAccounts}\"\n\n👉 Laharana ho fampiasanao: $selectedPaymentPhone.\n\nRehefa voalefa ny vola araka ny tokony ho izy dia tsindrio ny 'Voalefa / Sent' etsy ambany:",
            fr = "Veuillez transférer le montant de ${calculatedAmountMga.toInt()} Ariary sur le compte administrateur ci-dessous :\n\n👤 Comptes administratifs de paiements (Admin pay) :\n\n\"${config.adminMobileMoneyAccounts}\"\n\n👉 Votre compte expéditeur : $selectedPaymentPhone.\n\nUne fois le virement envoyé, veuillez l'acquitter en cliquant sur le bouton ci-dessous :",
            en = "Please send exactly ${calculatedAmountMga.toInt()} MGA to our administrative mobile money addresses:\n\n👤 Administrative Payment Accounts (Admin pays):\n\n\"${config.adminMobileMoneyAccounts}\"\n\n👉 Your sender mobile phone: $selectedPaymentPhone.\n\nOnce completed, click the confirmation button below:"
        )

        appendMessage(
            ChatMessage(
                text = displayInfo,
                isFromBot = true,
                options = listOf(translate("Voalefa soa aman-tsara! 👍", "Virement Envoyé! 👍", "Payment Sent! 👍"))
            )
        )
    }

    // Attach simulation screenshot image
    fun attachScreenshotToFlow(fileName: String) {
        uploadedProofImagePath = fileName
        appendMessage(
            ChatMessage(
                text = "📷 Capture de preuvo nafandray: $fileName",
                isFromBot = false,
                imagePath = fileName
            )
        )

        if (botStage == BotStage.RETRAIT_UPLOAD_SCREENSHOT || botStage == BotStage.RETRAIT_SHOW_ADMIN_ADDRESS) {
            processResponse("Fait / Sary")
        }
    }

    // Translate helper based on preference
    private fun translate(mg: String, fr: String, en: String): String {
        return when (currentLanguage) {
            "Malagasy" -> mg
            "Française" -> fr
            "English" -> en
            else -> mg
        }
    }

    // ============= ADMIN PANEL ACTIONS =============
    fun updateAdminConfig(
        baseRate: Double,
        threshold: Double,
        discountRate: Double,
        minAmt: Double,
        maxAmt: Double,
        limitWarn: Double,
        waNumber: String,
        devisesCSV: String,
        networksCSV: String,
        mobilesString: String,
        cryptoAddrsString: String
    ) {
        viewModelScope.launch {
            val updatedConfig = AdminConfig(
                baseUsdtRate = baseRate,
                thresholdUsdtAmount = threshold,
                lowCoursUsdtRate = discountRate,
                minAmount = minAmt,
                maxAmount = maxAmt,
                limitWarningAmount = limitWarn,
                whatsappNumber = waNumber,
                availableDevises = devisesCSV,
                availableWallets = networksCSV,
                adminMobileMoneyAccounts = mobilesString,
                adminCryptoAddresses = cryptoAddrsString
            )
            repository.saveConfig(updatedConfig)
        }
    }

    fun approveTransaction(transaction: TransactionRecord) {
        viewModelScope.launch {
            val updated = transaction.copy(status = "APPROVED")
            repository.updateTransaction(updated)
        }
    }

    fun rejectTransaction(transaction: TransactionRecord) {
        viewModelScope.launch {
            val updated = transaction.copy(status = "REJECTED")
            repository.updateTransaction(updated)
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }
}
