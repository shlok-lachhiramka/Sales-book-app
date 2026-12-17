package com.shlok.salesbook

import com.shlok.salesbook.data.PaymentMode
import com.shlok.salesbook.voice.VoiceParser
import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceParserTest {

    private fun check(
        spoken: String,
        item: String,
        qty: Double?,
        amount: Double?,
        mode: PaymentMode?,
    ) {
        val r = VoiceParser.parse(spoken)
        assertEquals("item for '$spoken'", item, r.itemName)
        assertEquals("qty for '$spoken'", qty, r.quantity)
        assertEquals("amount for '$spoken'", amount, r.amount)
        assertEquals("payment for '$spoken'", mode, r.payment)
    }

    @Test fun englishWithUnits() =
        check("school bag 2 piece 900 rupees cash", "School Bag", 2.0, 900.0, PaymentMode.CASH)

    @Test fun numbersWithoutUnits() =
        check("2 lunch box 300 online", "Lunch Box", 2.0, 300.0, PaymentMode.ONLINE)

    @Test fun onlyAmount() =
        check("water bottle 150", "Water Bottle", null, 150.0, null)

    @Test fun hindiDevanagari() =
        check("पानी की बोतल तीन 150 रुपये नकद", "पानी बोतल", 3.0, 150.0, PaymentMode.CASH)

    @Test fun hindiNumberWords() =
        check("tiffin do sau pachas upi", "Tiffin", null, 250.0, PaymentMode.ONLINE)

    @Test fun dedhSau() =
        check("pencil box 3 pcs dedh sau rupaye google pay", "Pencil Box", 3.0, 150.0, PaymentMode.ONLINE)

    @Test fun thousands() =
        check("trolley bag 1 hazar 200 cash", "Trolley Bag", null, 1200.0, PaymentMode.CASH)

    @Test fun twoPlainNumbers() =
        check("purse 2 500 phone pe", "Purse", 2.0, 500.0, PaymentMode.ONLINE)

    @Test fun rupeeSymbolAndCommas() =
        check("Wallet ₹1,250 cash", "Wallet", null, 1250.0, PaymentMode.CASH)

    @Test fun tinIsAnItem() =
        check("tin box 2 piece 80 cash", "Tin Box", 2.0, 80.0, PaymentMode.CASH)

    @Test fun devanagariDigits() =
        check("बैग २ पीस ५०० रुपए ऑनलाइन", "बैग", 2.0, 500.0, PaymentMode.ONLINE)

    @Test fun dozen() =
        check("pen 2 dozen 240 nakad", "Pen", 24.0, 240.0, PaymentMode.CASH)

    @Test fun saadeTeenSau() =
        check("bag saade teen sau cash", "Bag", null, 350.0, PaymentMode.CASH)
}
