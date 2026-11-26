package project.inventorymanager.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import project.inventorymanager.dto.demodata.DemoDataResponseDto;
import project.inventorymanager.service.DemoDataService;

@Tag(name = "Demo data", description = "Synthetic sales history for demonstration")
@RestController
@RequiredArgsConstructor
public class DemoDataController {
    private final DemoDataService demoDataService;

    @PostMapping("/admin/demo-data")
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Generate synthetic sales history",
            description = "Creates demo products, warehouse and shipments; "
                    + "the same seed always produces the same data")
    public DemoDataResponseDto generate(
            @RequestParam(defaultValue = "42") long seed,
            @RequestParam(defaultValue = "50") int products,
            @RequestParam(defaultValue = "24") int months) {
        return demoDataService.generate(seed, products, months);
    }
}
