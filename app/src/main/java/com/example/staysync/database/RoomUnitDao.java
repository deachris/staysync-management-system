package com.example.staysync.database;

import androidx.room.OnConflictStrategy;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.staysync.model.RoomUnit;
import java.util.List;

@Dao
public interface RoomUnitDao {
    @Insert
    long insert(RoomUnit room);

    @Update
    void update(RoomUnit room);

    @Delete
    void delete(RoomUnit room);

    @Query("SELECT * FROM rooms WHERE propertyId = :propertyId")
    List<RoomUnit> getByProperty(int propertyId);

    @Query("SELECT * FROM rooms WHERE id = :id LIMIT 1")
    RoomUnit getById(int id);

    @Query("DELETE FROM rooms WHERE propertyId = :propertyId")
    void deleteByProperty(int propertyId);

    @Query("SELECT MAX(capacity) FROM rooms WHERE propertyId = :propertyId")
    int getMaxCapacityByProperty(int propertyId);
    // Menyimpan atau memperbarui kamar dari server
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertFromServer(RoomUnit room);

}