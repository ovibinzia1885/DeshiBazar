package com.deshibazar.shop.service;

import com.deshibazar.shop.config.ShopProperties;
import com.deshibazar.shop.dto.Requests;
import com.deshibazar.shop.dto.Views.PaymentOption;
import com.deshibazar.shop.entity.PaymentMethod;
import com.deshibazar.shop.entity.ShopSettings;
import com.deshibazar.shop.repository.ShopSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SettingsService {

    private final ShopSettingsRepository repository;
    private final ShopProperties properties;

    public SettingsService(ShopSettingsRepository repository, ShopProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public ShopSettings get() {
        return repository.findById(ShopSettings.ID).orElseThrow();
    }

    public List<PaymentOption> paymentOptions() {
        ShopSettings settings = get();
        return Arrays.stream(PaymentMethod.values()).map(m -> new PaymentOption(m, m.getLabel(), m.isOnline(), m.isMobile(),
                isAvailable(m, settings), settings.numberFor(m), m == PaymentMethod.BANK_CARD)).toList();
    }

    public boolean isAvailable(PaymentMethod method, ShopSettings settings) {
        return switch (method) {
            case CASH_ON_DELIVERY -> true;
            case BKASH, NAGAD -> settings.numberFor(method) != null;
            case BANK_CARD -> properties.cardTestMode();
        };
    }

    @Transactional
    public ShopSettings update(Requests.Settings s) {
        ShopSettings settings = get();
        settings.update(s.deliveryInsideDhaka(), s.deliveryOutsideDhaka(), s.onlineChargePercent(),
                phone(s.bkashNumber()), phone(s.nagadNumber()));
        return settings;
    }

    private static String phone(String number) {
        return number == null || number.isBlank() ? null : UserService.normalisePhone(number);
    }
}
