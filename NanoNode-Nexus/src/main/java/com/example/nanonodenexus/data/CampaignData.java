package com.example.nanonodenexus.data;

import java.util.List;

public record CampaignData(List<MissionData> missions, LineData overmind, List<LineData> epilogue) {
}
