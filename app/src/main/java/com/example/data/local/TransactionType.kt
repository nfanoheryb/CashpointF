package com.example.data.local

enum class OperatorType(val label: String, val shortLabel: String) {
    MVOLA("MVola", "MVola"),
    ORANGE_MONEY("Orange Money", "Orange"),
    AIRTEL_MONEY("Airtel Money", "Airtel"),
    CASH("Cash", "Cash")
}

enum class TransactionType(val label: String) {
    DEPOT("Dépôt"),
    RETRAIT("Retrait"),
    FAHANA("Fahana"),
    FACTURE("Faktiora"),
    TRANSFERT_MIDITRA("Afindra Miditra"),
    TRANSFERT_MIVOAKA("Afindra Mivoaka")
}
