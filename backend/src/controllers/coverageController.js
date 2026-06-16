const { CoveragePrediction, Reading } = require('../models');

/**
 * Serves aggregated cell coverage analytics and predictive GIS map overlays.
 * GET /coverage
 */
exports.getCoverage = async (req, res) => {
  try {
    const { format } = req.query;

    // Fetch stored coverage predictions from the PostgreSQL database
    let predictions = await CoveragePrediction.findAll({
      order: [['zone_id', 'ASC']]
    });

    // If database is fresh, populate baseline default telemetry coverage cells around coordinates (Yaounde Anchor)
    if (predictions.length === 0) {
      predictions = await populateBaselinePredictions();
    }

    // Map database coverage classes to color codes for easy GIS rendering
    const colorMap = {
      'Good Coverage': '#4CAF50',
      'Average Coverage': '#FF9800',
      'Poor Coverage': '#F44336',
      'Coverage Hole': '#212121'
    };

    // If requester specified geojson format, parse into standard GeoJSON FeatureCollection Polygons format
    if (format === 'geojson') {
      const geojson = {
        type: 'FeatureCollection',
        features: predictions.map(p => {
          // Parse zone id to retrieve coordinate multipliers
          const { zone_id, coverage_class } = p;
          const [latIdx, lngIdx] = zone_id.split('_').slice(1).map(Number);
          
          // Base Yaounde coordinates
          const centerLat = 3.848;
          const centerLng = 11.502;
          
          // Generate square polygons dynamically mapping a local geographic grid
          const stepSize = 0.005; // ~500m spacing
          const minLat = centerLat + (latIdx * stepSize) - (stepSize / 2);
          const maxLat = minLat + stepSize;
          const minLng = centerLng + (lngIdx * stepSize) - (stepSize / 2);
          const maxLng = minLng + stepSize;

          return {
            type: 'Feature',
            id: p.id,
            properties: {
              zoneId: zone_id,
              coverageClass: coverage_class,
              rsrpThreshold: p.rsrp_threshold,
              colorHex: colorMap[coverage_class] || '#9E9E9E'
            },
            geometry: {
              type: 'Polygon',
              coordinates: [[
                [minLng, minLat],
                [maxLng, minLat],
                [maxLng, maxLat],
                [minLng, maxLat],
                [minLng, minLat] // Close polygon loop
              ]]
            }
          };
        })
      };

      return res.status(200).json(geojson);
    }

    // Default: return direct model JSON objects list
    return res.status(200).json({
      success: true,
      count: predictions.length,
      data: predictions
    });
  } catch (error) {
    console.error('Error in getCoverage:', error);
    return res.status(500).json({
      success: false,
      error: 'Internal server error while generating spatial coverage models.',
      details: error.message
    });
  }
};

/**
 * Secondary Helper: populates static mathematical geographic predictions if database is empty.
 */
async function populateBaselinePredictions() {
  const defaultZones = [
    { zone_index_lat: 0, zone_index_lng: 0, test_rsrp: -78, class: 'Good Coverage' },
    { zone_index_lat: 1, zone_index_lng: 0, test_rsrp: -85, class: 'Average Coverage' },
    { zone_index_lat: -1, zone_index_lng: 0, test_rsrp: -92, class: 'Average Coverage' },
    { zone_index_lat: 0, zone_index_lng: 1, test_rsrp: -70, class: 'Good Coverage' },
    { zone_index_lat: 0, zone_index_lng: -1, test_rsrp: -108, class: 'Poor Coverage' },
    { zone_index_lat: 1, zone_index_lng: 1, test_rsrp: -115, class: 'Coverage Hole' },
    { zone_index_lat: -1, zone_index_lng: -1, test_rsrp: -112, class: 'Coverage Hole' }
  ];

  const creations = defaultZones.map((z, idx) => {
    return {
      zone_id: `zone_${z.zone_index_lat}_${z.zone_index_lng}`,
      coverage_class: z.class,
      rsrp_threshold: z.test_rsrp
    };
  });

  return await CoveragePrediction.bulkCreate(creations);
}
