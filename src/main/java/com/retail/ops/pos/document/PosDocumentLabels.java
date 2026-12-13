package com.retail.ops.pos.document;

import com.retail.ops.catalog.model.UnitOfMeasure;
import com.retail.ops.pos.model.CashMovementType;
import com.retail.ops.pos.model.PaymentMethod;
import com.retail.ops.pos.model.ReturnDisposition;
import com.retail.ops.pos.model.ReturnReason;
import com.retail.ops.pos.model.SaleStatus;
import com.retail.ops.pos.model.ShiftStatus;
import org.springframework.stereotype.Component;

/**
 * POS sənədlərində ({@code ${labels.*}}) enum dəyərlərinin Azərbaycan dilində adları.
 */
@Component
public class PosDocumentLabels {

    public String paymentMethod(PaymentMethod method) {
        if (method == null) {
            return "";
        }
        return switch (method) {
            case CASH -> "Nağd";
            case CARD -> "Bank kartı";
            case QR_PAY -> "QR ödəniş";
            case GIFT_CARD -> "Hədiyyə kartı";
        };
    }

    public String saleStatus(SaleStatus status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case COMPLETED -> "Tamamlanıb";
            case VOIDED -> "Ləğv edilib";
            case PARTIALLY_RETURNED -> "Qismən qaytarılıb";
            case FULLY_RETURNED -> "Tam qaytarılıb";
        };
    }

    public String returnReason(ReturnReason reason) {
        if (reason == null) {
            return "";
        }
        return switch (reason) {
            case CUSTOMER_CHANGED_MIND -> "Müştəri fikrini dəyişib";
            case DEFECTIVE_OR_DAMAGED -> "Qüsurlu / zədələnmiş məhsul";
            case EXPIRED_PRODUCT -> "Son istifadə tarixi keçib";
            case WRONG_ITEM_SCANNED -> "Səhv məhsul vurulub";
            case PRICE_ERROR -> "Qiymət səhvi";
        };
    }

    public String disposition(ReturnDisposition disposition) {
        if (disposition == null) {
            return "";
        }
        return switch (disposition) {
            case RESTOCKABLE -> "Satışa qaytarıldı";
            case DAMAGED_WRITE_OFF -> "Yararsız — silindi";
        };
    }

    public String shiftStatus(ShiftStatus status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case OPEN -> "Açıq";
            case CLOSED -> "Bağlanıb";
            case DISCREPANCY_REVIEW -> "Kassa fərqi yoxlanılır";
        };
    }

    public String cashMovementType(CashMovementType type) {
        if (type == null) {
            return "";
        }
        return switch (type) {
            case FLOAT_IN -> "Kassaya mədaxil";
            case SAFE_DROP -> "Seyfə təhvil";
            case PAY_OUT -> "Kassadan məxaric";
        };
    }

    public String unit(UnitOfMeasure unit) {
        if (unit == null) {
            return "";
        }
        return switch (unit) {
            case PIECE -> "əd";
            case KILOGRAM -> "kq";
            case GRAM -> "q";
            case LITER -> "l";
            case MILLILITER -> "ml";
            case PACK -> "paket";
            case BOX -> "qutu";
        };
    }
}
