package com.recruitflow.repository;

import com.recruitflow.entity.IntegrationSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IntegrationSettingRepository extends JpaRepository<IntegrationSetting, Long> {
    Optional<IntegrationSetting> findBySettingKey(String settingKey);
    List<IntegrationSetting> findByCategoryOrderBySettingKeyAsc(IntegrationSetting.Category category);
    List<IntegrationSetting> findAllByOrderByCategoryAscSettingKeyAsc();
}
