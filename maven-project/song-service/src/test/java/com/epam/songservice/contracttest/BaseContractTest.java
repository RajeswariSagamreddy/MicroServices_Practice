package com.epam.songservice.contracttest;

import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;

import com.epam.songservice.SongServiceApplication;
import com.epam.songservice.controller.SongServiceController;
import com.epam.songservice.dto.SongDTO;
import com.epam.songservice.service.SongServiceImpl;

import io.restassured.module.mockmvc.RestAssuredMockMvc;

@SpringBootTest(classes=SongServiceApplication.class)
public class BaseContractTest {

	@Autowired
	private SongServiceController songController;
	
    @MockBean
    private SongServiceImpl songService;
    
    @BeforeEach
    public void setup() {
    	RestAssuredMockMvc.standaloneSetup(songController);
        SongDTO mockObj = new SongDTO();
		mockObj.setId(1);
        mockObj.setName("test song");
        mockObj.setAlbum("test album");
        mockObj.setArtist("test artist");
        mockObj.setYear("2024");
        mockObj.setDuration("03:45");
        when(songService.uploadSongDetails(mockObj, null)).thenReturn(ResponseEntity.ok().body(Map.of("id",1)));
        when(songService.deleteSongdata("1,2,3")).thenReturn(ResponseEntity.ok(Map.of("ids", List.of(1,2,3))));
    }
}
