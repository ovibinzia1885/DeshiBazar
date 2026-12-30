package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Requests.CourierData;
import com.deshibazar.shop.entity.Courier;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.CourierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** The couriers for than kapor. All other products have the normal delivery charge of the shop. */
@Service
@Transactional(readOnly = true)
public class CourierService {

    private final CourierRepository couriers;

    public CourierService(CourierRepository couriers) {
        this.couriers = couriers;
    }

    public List<Courier> all() {
        return couriers.findAllByOrderByName();
    }

    public List<Courier> active() {
        return couriers.findByActiveTrueOrderByName();
    }

    /** The courier of an order with than kapor, or null when the shop has no active courier. */
    public Courier choose(Long id) {
        List<Courier> active = active();
        if (active.isEmpty()) {
            return null;
        }
        return active.stream().filter(c -> c.getId().equals(id)).findFirst()
                .orElseThrow(() -> new ShopException("courierId", "Choose a courier"));
    }

    @Transactional
    public void add(CourierData data) {
        save(new Courier(), data);
    }

    @Transactional
    public void update(Long id, CourierData data) {
        save(find(id), data);
    }

    @Transactional
    public void delete(Long id) {
        couriers.delete(find(id));
    }

    private void save(Courier courier, CourierData data) {
        String name = data.name().strip();
        couriers.findByNameIgnoreCase(name).filter(c -> c != courier).ifPresent(c -> {
            throw new ShopException("name", "This courier already exists");
        });
        courier.update(name, data.insideDhaka(), data.outsideDhaka(), data.active());
        couriers.save(courier);
    }

    private Courier find(Long id) {
        return couriers.findById(id).orElseThrow(() -> new NotFoundException("No courier " + id));
    }
}
