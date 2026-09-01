package LLD03_Movie_Booking_System;



/*Functional Requirement
 *
 * 1.Search For movie by city
 * 2.view threater/cinema showing qa movie
 * 3.view available shows
 * 4.view seat layout
 * 5.select the seat/book the seatr
 * 6.make payment
 * 7.cancel book
 *
 *
 *
 *
 *
 * */

/*

Non Function Requirement
1. Avoid Double booking seat
2. Idempotancy--> to avoid double payment
3. fast seat loop up fast- redis

*/


/*
Core Entities

Movie
Theater
Screen
Show
Seat
ShowSeat
SeatType
User
Booking
BookingStatus
Payment
PaymentStatus


API's
SearchMovie
List<Movie> searchMovie(String searchWords)
List<Shows> getShows(String movieId)




*/

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class Movie {
    String movieId;
    String title;
    String metaData;
    int duration;
}

class City {
    List<Threater> theaters;
}

class Threater {
    String threaterId;
    String name;
    List<Screen> screens;


}


class Screen {

    String screenId;
    Map<SeatType, Seat> seatLayout;  //aggregation weak
}


enum SeatType {
    REGULAR,
    PREMIUM,
    RECLINER
}

class Show {

    String showId;
    Movie movie;
    Screen screen;
    LocalDateTime startTime;
    LocalDateTime endTime;

    List<ShowSeat> showSeats;//
}

class ShowSeat {
    String showId;
    Seat seat;
    SeatStatus status;
    double price;
}

public class Seat {
    String seatId;
    SeatType type;
}

enum SeatStatus {
    AVAILABLE,
    LOCKED,
    BOOKED
}

class User {
    String userId;
    String name;
    String email;
}

class Booking {
    String bookingId;
    User user;
    Show show;
    List<ShowSeat> bookedSeats;
    BookingStatus status;  //Failed,succesful, PENDING
    LocalDateTime createdAt;
}

enum BookingStatus {
    CREATED,
    CONFIRMED,
    CANCELLED,

}

class Payment {
    String paymentID;
    double amount;
    PaymentStatus status;
    LocalDateTime createdAt;
}

public enum PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED
}

class SeatLock {

    ShowSeat showSeat;
    long expiry;  //TTL

}

//Strategy
//payemntStrategy
//pricingStategy


//Factory
// PaymentFactory


//serviceLayer
//searchService
//PaymentService
//BookingService
//seatLockService

class SeatLockService {

    private final Map<String, SeatLock> lock = new ConcurrentHashMap<>();


    public boolean lockSeat(ShowSeat seat, String userId) {

        synchronized (seat) {
            SeatLock existingLock = lock.get(seat.seat.seatId);
            if (existingLock != null) {
                return false; // Seat is already locked
            }
            // Lock the seat
            SeatLock lock = new SeatLock(seat);
            lock.put(seatId + showId, lock);
        }
        return true;
    }

    public void unLocklSeat(String key) {
        lock.remove(key);

    }

}

class BookingService{

    SeatLockService seatLockService;
    PaymentService paymentService;


    public Booking bookSeat(User user,Show show,List<ShowSeat> showSeats) {

     /*   select seat
                Lock seats
                        Take payment
                                if payament failed
                                   Unlock Seat
                                           if Payment Succeed
                                              create Ticket
                                                      chnage the status of showSeat to booked
                remove deat from lock*/



        // Implementation for booking a seat
        try{
            for(ShowSeat seat : showSeats){
                // Implementation for each seat
                seatLockService.lockSeat(seat, user.userId);
            }
            //take payment
        }catch (){

        }

    }
}

public class Test {


}
