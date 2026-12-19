package dev.tifuseini.ledger.accounts.control;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

public final class Amounts {

    public  Amounts (){

    }

    public static String format(BigDecimal amount, Currency currency){
        return amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.UNNECESSARY).toPlainString();
    }
}
