package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.service.AiProviderClient.ToolCall;
import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;
import com.indocampas.indoestate.properties.service.MarketPriceService;
import com.indocampas.indoestate.workflows.repository.WorkflowRecordRepository;

class AiToolServiceTest {

    private PropertyRepository properties;
    private MarketPriceService market;
    private AiToolService tools;

    private final AiPrincipal buyer = new AiPrincipal("u-b", "buyer@example.com", "BUYER", "Buyer");
    private final AiPrincipal seller = new AiPrincipal("u-s", "seller@example.com", "SELLER", "Seller");

    private Property property(String id, String category, String locality, long price, double area) {
        Property p = new Property();
        p.setId(id);
        p.setTitle("Title " + id);
        p.setCategory(category);
        p.setLocality(locality);
        p.setAskingPrice(price);
        p.setAreaSqFt(area);
        p.setStatus("VERIFIED");
        p.setSellerEmail("secret-seller@example.com");
        p.setSellerName("Secret Seller");
        return p;
    }

    @BeforeEach
    void setUp() {
        properties = mock(PropertyRepository.class);
        market = mock(MarketPriceService.class);
        WorkflowRecordRepository workflow = mock(WorkflowRecordRepository.class);
        AiProperties config = new AiProperties();
        tools = new AiToolService(properties, market, workflow, new AiMessageSanitizer(config), config,
                new ObjectMapper().findAndRegisterModules());
        List<Property> pool = List.of(
                property("p1", "agriculturalLand", "Villupuram", 2_000_000, 43_560),
                property("p2", "agriculturalLand", "Chennai", 9_000_000, 43_560),
                property("p3", "apartmentsFlats", "Villupuram", 3_000_000, 900));
        when(market.livePool()).thenReturn(pool);
        when(properties.findById("p1")).thenReturn(Optional.of(pool.get(0)));
    }

    private ToolCall call(String name, String args) {
        return new ToolCall("c1", name, args);
    }

    @Test
    void searchFiltersByCategoryLocalityAndBudget() {
        String json = tools.execute(buyer, call(AiToolService.SEARCH_PROPERTIES,
                "{\"category\":\"agriculturalLand\",\"locality\":\"Villupuram\",\"max_price\":5000000}"),
                new AiToolService.Outcome());
        assertThat(json).contains("\"totalMatching\":1").contains("p1").doesNotContain("p2").doesNotContain("p3");
    }

    @Test
    void searchResultsNeverContainSellerDetails() {
        String json = tools.execute(buyer, call(AiToolService.SEARCH_PROPERTIES, "{}"), new AiToolService.Outcome());
        assertThat(json).doesNotContain("secret-seller").doesNotContain("Secret Seller");
    }

    @Test
    void getPropertyOnlyReturnsLiveListings() {
        Property pending = property("p9", "commercial", "X", 1, 1);
        pending.setStatus("PENDING_VERIFICATION");
        when(properties.findById("p9")).thenReturn(Optional.of(pending));
        String json = tools.execute(buyer, call(AiToolService.GET_PROPERTY, "{\"property_id\":\"p9\"}"),
                new AiToolService.Outcome());
        assertThat(json).contains("not found");
    }

    @Test
    void sellerToolsAreNotAvailableToBuyersAndViceVersa() {
        AiToolService.Outcome o = new AiToolService.Outcome();
        assertThat(tools.execute(buyer, call(AiToolService.MY_LISTINGS, "{}"), o)).contains("not available");
        assertThat(tools.execute(seller, call(AiToolService.MY_ACTIVITY, "{}"), o)).contains("not available");
    }

    @Test
    void myListingsAlwaysUsesTheAuthenticatedEmail() {
        when(properties.findBySellerEmailOrderByCreatedAtDesc(anyString())).thenReturn(List.of());
        tools.execute(seller, call(AiToolService.MY_LISTINGS, "{\"email\":\"someone-else@example.com\"}"),
                new AiToolService.Outcome());
        verify(properties).findBySellerEmailOrderByCreatedAtDesc("seller@example.com");
    }

    @Test
    void specsDependOnTheMode() {
        assertThat(tools.specsFor("SELLER")).extracting(s -> s.name()).contains(AiToolService.MY_LISTINGS)
                .doesNotContain(AiToolService.MY_ACTIVITY);
        assertThat(tools.specsFor("BUYER")).extracting(s -> s.name()).contains(AiToolService.MY_ACTIVITY)
                .doesNotContain(AiToolService.MY_LISTINGS);
    }

    @Test
    void actionsAreWhitelistedPerMode() {
        AiToolService.Outcome o = new AiToolService.Outcome();
        String bad = tools.execute(buyer, call(AiToolService.SUGGEST_ACTION, "{\"type\":\"OPEN_ADD_PROPERTY\"}"), o);
        assertThat(bad).contains("not available");
        assertThat(o.actions()).isEmpty();

        tools.execute(buyer, call(AiToolService.SUGGEST_ACTION, "{\"type\":\"OPEN_EXPLORE\"}"), o);
        tools.execute(buyer, call(AiToolService.SUGGEST_ACTION,
                "{\"type\":\"REQUEST_SITE_VISIT\",\"property_id\":\"p1\"}"), o);
        assertThat(o.actions()).extracting(a -> a.type()).containsExactly("OPEN_EXPLORE", "REQUEST_SITE_VISIT");
        assertThat(o.actions().get(1).propertyId()).isEqualTo("p1");
    }

    @Test
    void siteVisitActionNeedsARealLiveProperty() {
        AiToolService.Outcome o = new AiToolService.Outcome();
        when(properties.findById(any())).thenReturn(Optional.empty());
        tools.execute(buyer, call(AiToolService.SUGGEST_ACTION,
                "{\"type\":\"REQUEST_SITE_VISIT\",\"property_id\":\"made-up\"}"), o);
        assertThat(o.actions()).isEmpty();
    }

    @Test
    void adminSupportOnlyFlagsTheNeed() {
        AiToolService.Outcome o = new AiToolService.Outcome();
        tools.execute(buyer, call(AiToolService.SUGGEST_ADMIN, "{\"reason\":\"Payment dispute\"}"), o);
        assertThat(o.needsAdminSupport()).isTrue();
        assertThat(o.supportReason()).isEqualTo("Payment dispute");
    }

    @Test
    void unknownToolsAndBrokenArgumentsAreHandled() {
        AiToolService.Outcome o = new AiToolService.Outcome();
        assertThat(tools.execute(buyer, call("delete_everything", "{}"), o)).contains("not available");
        assertThat(tools.execute(buyer, call(AiToolService.SEARCH_PROPERTIES, "not json"), o))
                .contains("totalMatching");
    }
}
