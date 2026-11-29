package com.cleanspot.config;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.cleanspot.entity.Facility;
import com.cleanspot.entity.FacilityType;
import com.cleanspot.repository.FacilityRepository;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class FacilityInitializer implements ApplicationRunner {
	private final FacilityRepository facilityRepository;

	public FacilityInitializer(FacilityRepository facilityRepository) {
		this.facilityRepository = facilityRepository;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (facilityRepository.count() != 0) {
			return;
		}
		facilityRepository.saveAll(List.of(
				new Facility("Public Toilet - Railway Station", FacilityType.PUBLIC_TOILET, "Railway Station"),
				new Facility("Public Park - Gandhi Park", FacilityType.PARK, "Gandhi Park"),
				new Facility("Public Toilet - Bus Stand", FacilityType.PUBLIC_TOILET, "Bus Stand"),
				new Facility("Community Hall - Main Area", FacilityType.COMMUNITY_HALL, "Main Area"),
				new Facility("Public Toilet - Government Hospital", FacilityType.PUBLIC_TOILET, "Government Hospital")));
	}
}
