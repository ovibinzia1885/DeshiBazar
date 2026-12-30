package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Districts;
import com.deshibazar.shop.dto.Requests.AddressData;
import com.deshibazar.shop.dto.Views.AddressView;
import com.deshibazar.shop.entity.Address;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.AddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** The address book of a customer. Exactly one address is the default, as long as there is any. */
@Service
@Transactional
public class AddressService {

    private static final int MAX_ADDRESSES = 10;

    private final AddressRepository addresses;

    public AddressService(AddressRepository addresses) {
        this.addresses = addresses;
    }

    @Transactional(readOnly = true)
    public List<AddressView> list(Long userId) {
        return addresses.findByUserIdOrderByDefaultAddressDescIdAsc(userId).stream().map(AddressView::of).toList();
    }

    public AddressView add(Long userId, AddressData data) {
        if (list(userId).size() >= MAX_ADDRESSES) {
            throw new ShopException("You can save up to " + MAX_ADDRESSES + " addresses");
        }
        return save(new Address(userId), data);
    }

    public AddressView update(Long userId, Long id, AddressData data) {
        return save(find(userId, id), data);
    }

    public void delete(Long userId, Long id) {
        addresses.delete(find(userId, id));
        addresses.flush();
        List<Address> left = addresses.findByUserIdOrderByDefaultAddressDescIdAsc(userId);
        if (!left.isEmpty()) {
            left.getFirst().setDefaultAddress(true);
        }
    }

    private AddressView save(Address address, AddressData data) {
        if (!Districts.ALL.contains(data.district())) {
            throw new ShopException("district", "Choose a district from the list");
        }
        address.update(data.label().strip(), data.recipientName().strip(), UserService.normalisePhone(data.phone()),
                data.district(), data.area().strip(), data.details().strip());
        List<Address> others = addresses.findByUserIdOrderByDefaultAddressDescIdAsc(address.getUserId()).stream()
                .filter(a -> !a.getId().equals(address.getId())).toList();
        if (data.defaultAddress() || others.stream().noneMatch(Address::isDefaultAddress)) {
            others.forEach(a -> a.setDefaultAddress(false));
            address.setDefaultAddress(true);
        }
        return AddressView.of(addresses.save(address));
    }

    private Address find(Long userId, Long id) {
        return addresses.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("No address " + id));
    }
}
