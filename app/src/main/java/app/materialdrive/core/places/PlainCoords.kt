package app.materialdrive.core.places

import java.math.BigDecimal
import java.math.RoundingMode

// Double.toString writes tiny values as 5.0E-4, which neither API accepts.
internal fun plainCoord(value: Double): String =
    BigDecimal(value).setScale(7, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
