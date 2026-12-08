package com.example.staysync.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.staysync.model.Property;
import java.util.List;

@Dao
public interface PropertyDao {
    @Insert
    long insert(Property property);

    @Update
    void update(Property property);

    @Delete
    void delete(Property property);

    @Query("SELECT * FROM properties WHERE ownerId = :ownerId ORDER BY id DESC")
    List<Property> getByOwner(int ownerId);

    @Query("SELECT * FROM properties ORDER BY id DESC")
    List<Property> getAll();

    @Query("SELECT * FROM properties WHERE id = :id LIMIT 1")
    Property getById(int id);
}