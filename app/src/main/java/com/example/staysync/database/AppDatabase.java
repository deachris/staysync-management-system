package com.example.staysync.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.model.Property;
import com.example.staysync.model.Review;
import com.example.staysync.model.RoomMedia;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.User;
import com.example.staysync.model.Wishlist;

@Database(entities = {User.class, Property.class, RoomUnit.class, RoomMedia.class,
        Booking.class, Wishlist.class, Payment.class, Review.class},
        version = 5, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract UserDao userDao();
    public abstract PropertyDao propertyDao();
    public abstract RoomUnitDao roomUnitDao();
    public abstract RoomMediaDao roomMediaDao();
    public abstract BookingDao bookingDao();
    public abstract WishlistDao wishlistDao();
    public abstract PaymentDao paymentDao();
    public abstract ReviewDao reviewDao();

    private static AppDatabase instance;

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "staysync.db")
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return instance;
    }
}
