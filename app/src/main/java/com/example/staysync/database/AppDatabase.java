package com.example.staysync.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomMedia;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.User;

@Database(entities = {User.class, Property.class, RoomUnit.class, RoomMedia.class},
        version = 3, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract UserDao userDao();
    public abstract PropertyDao propertyDao();
    public abstract RoomUnitDao roomUnitDao();
    public abstract RoomMediaDao roomMediaDao();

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