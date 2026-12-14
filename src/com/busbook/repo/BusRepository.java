package com.busbook.repo;

import com.busbook.exception.BusBookingException;
import com.busbook.model.Bus;
import java.util.List;
import java.util.Optional;

public interface BusRepository {
    void save(Bus bus) throws BusBookingException;
    long count() throws BusBookingException;
    Optional<Bus> findById(String id) throws BusBookingException;
    List<Bus> findAll() throws BusBookingException;
    List<String> cities() throws BusBookingException;
    /** Re-fits a stored bus as a sleeper. Returns false, changing nothing, if it has upcoming tickets. */
    boolean convertToSleeper(Bus sleeper) throws BusBookingException;
}
