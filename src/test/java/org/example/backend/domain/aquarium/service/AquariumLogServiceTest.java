package org.example.backend.domain.aquarium.service;

import org.example.backend.domain.aquarium.dto.AquariumLogRequestDto;
import org.example.backend.domain.aquarium.dto.AquariumLogResponseDto;
import org.example.backend.domain.aquarium.entity.Aquarium;
import org.example.backend.domain.aquarium.entity.AquariumLog;
import org.example.backend.domain.aquarium.repository.AquariumLogRepository;
import org.example.backend.domain.aquarium.repository.AquariumRepository;
import org.example.backend.domain.member.entity.Member;
import org.example.backend.domain.member.repository.MemberRepository;
import org.example.backend.global.exception.BusinessException;
import org.example.backend.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AquariumLogServiceTest {

    @Autowired
    private AquariumLogService aquariumLogService;

    @Autowired
    private AquariumLogRepository aquariumLogRepository;

    @Autowired
    private AquariumRepository aquariumRepository;

    @Autowired
    private MemberRepository memberRepository;

    private Member testMember;
    private Aquarium testAquarium;

    @BeforeEach
    void setUp() {
        // 테스트용 Member 생성
        testMember = Member.builder()
                .email("test@test.com")
                .password("password123")
                .nickname("testUser")
                .profileImage(null)
                .build();
        memberRepository.save(testMember);

        // 테스트용 Aquarium 생성
        testAquarium = new Aquarium(testMember, "테스트 어항");
        aquariumRepository.save(testAquarium);
    }

    @Test
    @DisplayName("어항 로그 생성 성공")
    void createLog_Success() {
        // given
        AquariumLogRequestDto requestDto = AquariumLogRequestDto.builder()
                .aquariumId(testAquarium.getId())
                .temperature(25.5)
                .ph(7.0)
                .logDate(LocalDateTime.now())
                .build();

        // when
        AquariumLogResponseDto responseDto = aquariumLogService.createLog(requestDto);

        // then
        assertThat(responseDto).isNotNull();
        assertThat(responseDto.getAquariumId()).isEqualTo(testAquarium.getId());
        assertThat(responseDto.getTemperature()).isEqualTo(25.5);
        assertThat(responseDto.getPh()).isEqualTo(7.0);
        assertThat(responseDto.getLogDate()).isNotNull();

        // DB에 저장되었는지 확인
        AquariumLog savedLog = aquariumLogRepository.findById(responseDto.getLogId())
                .orElseThrow();
        assertThat(savedLog.getTemperature()).isEqualTo(25.5);
        assertThat(savedLog.getPh()).isEqualTo(7.0);
    }

    @Test
    @DisplayName("어항 로그 생성 - temperature와 ph가 null일 수 있음")
    void createLog_WithNullValues_Success() {
        // given
        AquariumLogRequestDto requestDto = AquariumLogRequestDto.builder()
                .aquariumId(testAquarium.getId())
                .temperature(null)
                .ph(null)
                .logDate(LocalDateTime.now())
                .build();

        // when
        AquariumLogResponseDto responseDto = aquariumLogService.createLog(requestDto);

        // then
        assertThat(responseDto).isNotNull();
        assertThat(responseDto.getTemperature()).isNull();
        assertThat(responseDto.getPh()).isNull();
    }

    @Test
    @DisplayName("어항 로그 생성 실패 - 존재하지 않는 어항")
    void createLog_Fail_WhenAquariumNotFound() {
        // given
        Long nonExistentAquariumId = 999L;
        AquariumLogRequestDto requestDto = AquariumLogRequestDto.builder()
                .aquariumId(nonExistentAquariumId)
                .temperature(25.5)
                .ph(7.0)
                .logDate(LocalDateTime.now())
                .build();

        // when & then
        assertThatThrownBy(() -> aquariumLogService.createLog(requestDto))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AQUARIUM_NOT_FOUND);
    }

    @Test
    @DisplayName("어항 로그 목록 조회 성공")
    void getLogsByAquariumId_Success() {
        // given
        AquariumLog log1 = AquariumLog.builder()
                .aquarium(testAquarium)
                .temperature(25.0)
                .ph(7.0)
                .logDate(LocalDateTime.now().minusDays(2))
                .build();
        AquariumLog log2 = AquariumLog.builder()
                .aquarium(testAquarium)
                .temperature(26.0)
                .ph(7.2)
                .logDate(LocalDateTime.now().minusDays(1))
                .build();
        aquariumLogRepository.save(log1);
        aquariumLogRepository.save(log2);

        // when
        List<AquariumLogResponseDto> logs = aquariumLogService.getLogsByAquariumId(testAquarium.getId());

        // then
        assertThat(logs).hasSize(2);
        assertThat(logs).extracting(AquariumLogResponseDto::getTemperature)
                .containsExactlyInAnyOrder(25.0, 26.0);
    }

    @Test
    @DisplayName("어항 로그 목록 조회 - 로그가 없을 때 빈 리스트 반환")
    void getLogsByAquariumId_EmptyList_WhenNoLogs() {
        // when
        List<AquariumLogResponseDto> logs = aquariumLogService.getLogsByAquariumId(testAquarium.getId());

        // then
        assertThat(logs).isEmpty();
    }

    @Test
    @DisplayName("어항 로그 수정 성공")
    void updateLog_Success() {
        // given
        AquariumLog existingLog = AquariumLog.builder()
                .aquarium(testAquarium)
                .temperature(25.0)
                .ph(7.0)
                .logDate(LocalDateTime.now().minusDays(1))
                .build();
        aquariumLogRepository.save(existingLog);

        LocalDateTime newLogDate = LocalDateTime.now();
        AquariumLogRequestDto updateDto = AquariumLogRequestDto.builder()
                .aquariumId(testAquarium.getId())
                .temperature(27.0)
                .ph(7.5)
                .logDate(newLogDate)
                .build();

        // when
        AquariumLogResponseDto responseDto = aquariumLogService.updateLog(existingLog.getLogId(), updateDto);

        // then
        assertThat(responseDto.getTemperature()).isEqualTo(27.0);
        assertThat(responseDto.getPh()).isEqualTo(7.5);
        assertThat(responseDto.getLogDate()).isEqualTo(newLogDate);
        assertThat(responseDto.getLogId()).isEqualTo(existingLog.getLogId());

        // DB에서 확인
        AquariumLog updatedLog = aquariumLogRepository.findById(existingLog.getLogId())
                .orElseThrow();
        assertThat(updatedLog.getTemperature()).isEqualTo(27.0);
        assertThat(updatedLog.getPh()).isEqualTo(7.5);
    }

    @Test
    @DisplayName("어항 로그 수정 - temperature와 ph를 null로 변경 가능")
    void updateLog_WithNullValues_Success() {
        // given
        AquariumLog existingLog = AquariumLog.builder()
                .aquarium(testAquarium)
                .temperature(25.0)
                .ph(7.0)
                .logDate(LocalDateTime.now())
                .build();
        aquariumLogRepository.save(existingLog);

        AquariumLogRequestDto updateDto = AquariumLogRequestDto.builder()
                .aquariumId(testAquarium.getId())
                .temperature(null)
                .ph(null)
                .logDate(LocalDateTime.now())
                .build();

        // when
        AquariumLogResponseDto responseDto = aquariumLogService.updateLog(existingLog.getLogId(), updateDto);

        // then
        assertThat(responseDto.getTemperature()).isNull();
        assertThat(responseDto.getPh()).isNull();
    }

    @Test
    @DisplayName("어항 로그 수정 실패 - 존재하지 않는 로그")
    void updateLog_Fail_WhenLogNotFound() {
        // given
        Long nonExistentLogId = 999L;
        AquariumLogRequestDto updateDto = AquariumLogRequestDto.builder()
                .aquariumId(testAquarium.getId())
                .temperature(27.0)
                .ph(7.5)
                .logDate(LocalDateTime.now())
                .build();

        // when & then
        assertThatThrownBy(() -> aquariumLogService.updateLog(nonExistentLogId, updateDto))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AQUARIUM_LOG_NOT_FOUND);
    }

    @Test
    @DisplayName("어항 로그 수정 실패 - 존재하지 않는 어항")
    void updateLog_Fail_WhenAquariumNotFound() {
        // given
        AquariumLog existingLog = AquariumLog.builder()
                .aquarium(testAquarium)
                .temperature(25.0)
                .ph(7.0)
                .logDate(LocalDateTime.now())
                .build();
        aquariumLogRepository.save(existingLog);

        Long nonExistentAquariumId = 999L;
        AquariumLogRequestDto updateDto = AquariumLogRequestDto.builder()
                .aquariumId(nonExistentAquariumId)
                .temperature(27.0)
                .ph(7.5)
                .logDate(LocalDateTime.now())
                .build();

        // when & then
        assertThatThrownBy(() -> aquariumLogService.updateLog(existingLog.getLogId(), updateDto))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AQUARIUM_NOT_FOUND);
    }

    @Test
    @DisplayName("어항 로그 삭제 성공")
    void deleteLog_Success() {
        // given
        AquariumLog log = AquariumLog.builder()
                .aquarium(testAquarium)
                .temperature(25.0)
                .ph(7.0)
                .logDate(LocalDateTime.now())
                .build();
        aquariumLogRepository.save(log);
        Long logId = log.getLogId();

        // when
        aquariumLogService.deleteLog(logId);

        // then
        assertThat(aquariumLogRepository.findById(logId)).isEmpty();
    }

    @Test
    @DisplayName("어항 로그 삭제 실패 - 존재하지 않는 로그")
    void deleteLog_Fail_WhenLogNotFound() {
        // given
        Long nonExistentLogId = 999L;

        // when & then
        assertThatThrownBy(() -> aquariumLogService.deleteLog(nonExistentLogId))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AQUARIUM_LOG_NOT_FOUND);
    }
}


