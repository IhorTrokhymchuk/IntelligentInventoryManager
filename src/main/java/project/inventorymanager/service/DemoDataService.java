package project.inventorymanager.service;

import project.inventorymanager.dto.demodata.DemoDataResponseDto;

public interface DemoDataService {
    DemoDataResponseDto generate(long seed, int products, int months);
}
