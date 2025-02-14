package com.epam.songservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "song")
public class SongEntity {

	@Id
    @NotNull(message = "ID is required.")
    private Integer id;  // foreign key to the Resource entity ID

    @NotNull(message = "Name is required.")
    @Size(min = 1, max = 100, message = "Name must be between 1 and 100 characters.")
    private String name;

    @NotNull(message = "Artist is required.")
    @Size(min = 1, max = 100, message = "Artist must be between 1 and 100 characters.")
    private String artist;

    @NotNull(message = "Album is required.")
    @Size(min = 1, max = 100, message = "Album must be between 1 and 100 characters.")
    private String album;

    @NotNull(message = "Duration is required.")
    @Pattern(regexp = "^([0-9]{2}):([0-5][0-9])$", message = "Duration must be in the format mm:ss with leading zeros.")
    private String duration;

    @NotNull(message = "Year is required.")
    @Pattern(regexp = "^(19|20)\\d{2}$", message = "Year must be in the format YYYY (1900-2099).")
    private String year;
    
	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getArtist() {
		return artist;
	}

	public void setArtist(String artist) {
		this.artist = artist;
	}

	public String getAlbum() {
		return album;
	}

	public void setAlbum(String album) {
		this.album = album;
	}

	public String getDuration() {
		return duration;
	}

	public void setDuration(String duration) {
		this.duration = duration;
	}

	public String getYear() {
		return year;
	}

	public void setYear(String year) {
		this.year = year;
	}
	
	
}
