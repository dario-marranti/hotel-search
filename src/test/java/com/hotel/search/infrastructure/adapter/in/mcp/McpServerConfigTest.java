package com.hotel.search.infrastructure.adapter.in.mcp;

import com.hotel.search.application.port.in.CountUseCase;
import com.hotel.search.application.port.in.SearchUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallbackProvider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class McpServerConfigTest {

    @Test
    void hotelSearchToolCallbackProvider_shouldRegisterToolsBean() {
        McpServerConfig config = new McpServerConfig();
        HotelSearchMcpTools tools = new HotelSearchMcpTools(
                mock(SearchUseCase.class),
                mock(CountUseCase.class)
        );

        ToolCallbackProvider provider = config.hotelSearchToolCallbackProvider(tools);

        assertThat(provider).isNotNull();
        assertThat(provider.getToolCallbacks()).hasSize(2);
    }
}