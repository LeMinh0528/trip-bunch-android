package com.capybanana.tripbunch.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector
import com.capybanana.tripbunch.core.model.Category

/**
 * One place for every UI icon: Material Symbols Rounded (FILL 0, wght 400, GRAD 0, opsz 24), as in the wireframes
 * and DESIGN.md. `*Filled` = FILL 1 for selected states (navigation bar, category tile, favourite).
 * The glyphs live in the generated [Symbols] (tools/generate_icons.py reads the Symbols names used below).
 * Names stay the Lucide names of the wireframe HTML so iOS can mirror them.
 */
object TripIcons {
    val Back: ImageVector get() = Symbols.arrowBack
    val Close: ImageVector get() = Symbols.close
    val ChevronRight: ImageVector get() = Symbols.chevronRight
    val ChevronLeft: ImageVector get() = Symbols.chevronLeft
    val ChevronDown: ImageVector get() = Symbols.expandMore
    val ChevronUp: ImageVector get() = Symbols.expandLess
    val ArrowRight: ImageVector get() = Symbols.arrowForward
    val ArrowUpRight: ImageVector get() = Symbols.northEast
    val ArrowDownLeft: ImageVector get() = Symbols.southWest
    val Transfer: ImageVector get() = Symbols.swapHoriz
    val Plus: ImageVector get() = Symbols.add
    val More: ImageVector get() = Symbols.moreVert
    val Edit: ImageVector get() = Symbols.edit
    val Delete: ImageVector get() = Symbols.delete
    val Share: ImageVector get() = Symbols.share
    val Send: ImageVector get() = Symbols.send
    val Chat: ImageVector get() = Symbols.chat
    val Forum: ImageVector get() = Symbols.forum
    val Copy: ImageVector get() = Symbols.contentCopy
    val Paste: ImageVector get() = Symbols.contentPaste
    val Link: ImageVector get() = Symbols.link
    val LinkOff: ImageVector get() = Symbols.linkOff
    val QrCode: ImageVector get() = Symbols.qrCode
    val ScanQr: ImageVector get() = Symbols.qrCodeScanner
    val Search: ImageVector get() = Symbols.search
    val Clear: ImageVector get() = Symbols.cancel
    val Info: ImageVector get() = Symbols.info
    val Warning: ImageVector get() = Symbols.warning
    val Alert: ImageVector get() = Symbols.error
    val Check: ImageVector get() = Symbols.check
    val CheckDouble: ImageVector get() = Symbols.doneAll
    val Sync: ImageVector get() = Symbols.sync
    val CloudOff: ImageVector get() = Symbols.cloudOff
    val WifiOff: ImageVector get() = Symbols.wifiOff
    val Retry: ImageVector get() = Symbols.refresh
    val Star: ImageVector get() = Symbols.star
    val StarFilled: ImageVector get() = Symbols.starFilled
    val Heart: ImageVector get() = Symbols.favorite
    val HeartFilled: ImageVector get() = Symbols.favoriteFilled
    val Home: ImageVector get() = Symbols.home
    val HomeFilled: ImageVector get() = Symbols.homeFilled
    val Stats: ImageVector get() = Symbols.barChart
    val StatsFilled: ImageVector get() = Symbols.barChartFilled
    val Settings: ImageVector get() = Symbols.settings
    val SettingsFilled: ImageVector get() = Symbols.settingsFilled
    val Calendar: ImageVector get() = Symbols.calendarMonth
    val CalendarDay: ImageVector get() = Symbols.calendarToday
    val CalendarCheck: ImageVector get() = Symbols.eventAvailable
    val CalendarPlus: ImageVector get() = Symbols.calendarAddOn
    val Clock: ImageVector get() = Symbols.schedule
    val Hourglass: ImageVector get() = Symbols.hourglassEmpty
    val MapPin: ImageVector get() = Symbols.locationOn
    val Map: ImageVector get() = Symbols.map
    val Route: ImageVector get() = Symbols.route
    val Grip: ImageVector get() = Symbols.dragIndicator
    val Grid: ImageVector get() = Symbols.gridView
    val Globe: ImageVector get() = Symbols.public
    val Wallet: ImageVector get() = Symbols.accountBalanceWallet
    val Bank: ImageVector get() = Symbols.accountBalance
    val Receipt: ImageVector get() = Symbols.receipt
    val ReceiptText: ImageVector get() = Symbols.receiptLong
    val ReceiptTextFilled: ImageVector get() = Symbols.receiptLongFilled
    val PaymentsFilled: ImageVector get() = Symbols.paymentsFilled
    val CheckCircleFilled: ImageVector get() = Symbols.checkCircleFilled
    val Chart: ImageVector get() = Symbols.barChart
    val Download: ImageVector get() = Symbols.download
    val Spreadsheet: ImageVector get() = Symbols.tableView
    val Flag: ImageVector get() = Symbols.flag
    val FlagFilled: ImageVector get() = Symbols.flagFilled
    val Play: ImageVector get() = Symbols.playArrow
    val Archive: ImageVector get() = Symbols.archive
    val ArchiveFilled: ImageVector get() = Symbols.archiveFilled
    val Lock: ImageVector get() = Symbols.lock
    val History: ImageVector get() = Symbols.history
    val Users: ImageVector get() = Symbols.group
    val User: ImageVector get() = Symbols.person
    val UserPlus: ImageVector get() = Symbols.personAdd
    val UserX: ImageVector get() = Symbols.personRemove
    val UserCog: ImageVector get() = Symbols.manageAccounts
    val Shield: ImageVector get() = Symbols.verifiedUser
    val Approval: ImageVector get() = Symbols.approval
    val Scale: ImageVector get() = Symbols.balance
    val Key: ImageVector get() = Symbols.key
    val Keyboard: ImageVector get() = Symbols.keyboard
    val Languages: ImageVector get() = Symbols.translate
    val Appearance: ImageVector get() = Symbols.contrast
    val Smartphone: ImageVector get() = Symbols.smartphone
    val Sun: ImageVector get() = Symbols.lightMode
    val Moon: ImageVector get() = Symbols.darkMode
    val LogOut: ImageVector get() = Symbols.logout
    val LogIn: ImageVector get() = Symbols.login
    val Mail: ImageVector get() = Symbols.mail
    val MailOpen: ImageVector get() = Symbols.drafts
    val Flashlight: ImageVector get() = Symbols.flashlightOn
    val Images: ImageVector get() = Symbols.photoLibrary
    val CameraOff: ImageVector get() = Symbols.noPhotography
    val Plane: ImageVector get() = Symbols.flight
    val PlaneTakeoff: ImageVector get() = Symbols.flightTakeoff
    val Sparkle: ImageVector get() = Symbols.autoAwesome
    val Rotate: ImageVector get() = Symbols.rotateRight
    // Chuẩn bị (SCR-036): tab tile, suggestions, done card, due date.
    val Checklist: ImageVector get() = Symbols.checklist
    val Lightbulb: ImageVector get() = Symbols.lightbulb
    val TaskDone: ImageVector get() = Symbols.taskAlt
    val Event: ImageVector get() = Symbols.event
}

/** Category icon (Material Symbols Rounded); [filled] = FILL 1 for the selected category tile. */
fun Category.icon(filled: Boolean = false): ImageVector = when (this) {
    Category.FOOD -> if (filled) Symbols.restaurantFilled else Symbols.restaurant
    Category.DRINKS -> if (filled) Symbols.localDrinkFilled else Symbols.localDrink
    Category.COFFEE -> if (filled) Symbols.coffeeFilled else Symbols.coffee
    Category.GROCERIES -> if (filled) Symbols.shoppingBasketFilled else Symbols.shoppingBasket
    Category.STAY -> if (filled) Symbols.bedFilled else Symbols.bed
    Category.FLIGHT -> if (filled) Symbols.flightFilled else Symbols.flight
    Category.COACH -> if (filled) Symbols.trainFilled else Symbols.train
    Category.TRANSPORT -> if (filled) Symbols.directionsBusFilled else Symbols.directionsBus
    Category.RENTAL -> if (filled) Symbols.carRentalFilled else Symbols.carRental
    Category.FUEL -> if (filled) Symbols.localGasStationFilled else Symbols.localGasStation
    Category.SIGHT -> if (filled) Symbols.museumFilled else Symbols.museum
    Category.ENTERTAINMENT -> if (filled) Symbols.musicNoteFilled else Symbols.musicNote
    Category.ACTIVITY -> if (filled) Symbols.confirmationNumberFilled else Symbols.confirmationNumber
    Category.TOUR -> if (filled) Symbols.tourFilled else Symbols.tour
    Category.SHOPPING -> if (filled) Symbols.shoppingBagFilled else Symbols.shoppingBag
    Category.GIFT -> if (filled) Symbols.redeemFilled else Symbols.redeem
    Category.SPA -> if (filled) Symbols.spaFilled else Symbols.spa
    Category.HEALTH -> if (filled) Symbols.medicationFilled else Symbols.medication
    Category.LAUNDRY -> if (filled) Symbols.localLaundryServiceFilled else Symbols.localLaundryService
    Category.TELECOM -> if (filled) Symbols.simCardFilled else Symbols.simCard
    Category.VISA -> if (filled) Symbols.badgeFilled else Symbols.badge
    Category.INSURANCE -> if (filled) Symbols.verifiedUserFilled else Symbols.verifiedUser
    Category.TIPS -> if (filled) Symbols.paymentsFilled else Symbols.payments
    Category.FEES -> if (filled) Symbols.receiptFilled else Symbols.receipt
    Category.OTHER -> if (filled) Symbols.categoryFilled else Symbols.category
}
