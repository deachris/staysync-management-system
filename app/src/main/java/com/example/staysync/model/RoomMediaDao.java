package com.example.staysync.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import com.example.staysync.model.RoomMedia;
import java.util.List;
import androidx.room.OnConflictStrategy;

@Dao
public interface RoomMediaDao {
    @Insert
    long insert(RoomMedia media);

    @Delete
    void delete(RoomMedia media);

    @Query("SELECT * FROM room_media WHERE roomId = :roomId ORDER BY createdAt DESC")
    List<RoomMedia> getByRoom(int roomId);

    @Query("SELECT * FROM room_media WHERE id = :id")
    RoomMedia getById(int id);

    @Query("DELETE FROM room_media WHERE roomId = :roomId")
    void deleteByRoom(int roomId);

}