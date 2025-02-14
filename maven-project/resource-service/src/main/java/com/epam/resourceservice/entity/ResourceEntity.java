package com.epam.resourceservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name="resource")
public class ResourceEntity {

	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	private Integer id;
	
	@Lob
	@Column(name = "mp3file", columnDefinition = "oid")
    private byte[] mp3File;
	
	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public byte[] getMp3File() {
		return mp3File;
	}

	public void setMp3File(byte[] mp3File) {
		this.mp3File = mp3File;
	}
}
