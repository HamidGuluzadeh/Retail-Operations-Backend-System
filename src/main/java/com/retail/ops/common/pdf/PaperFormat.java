package com.retail.ops.common.pdf;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

/**
 * PDF sənədinin kağız formatı.
 * {@link #THERMAL_80MM} kassa printerinin lent kağızıdır: səhifənin hündürlüyü məzmuna görə hesablanır.
 */
@Getter
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public enum PaperFormat {
    THERMAL_80MM(80f, null, 4f),
    A4(210f, 297f, 15f);

    float widthMm;
    Float heightMm;
    float marginMm;

    public boolean isRoll() {
        return heightMm == null;
    }
}
