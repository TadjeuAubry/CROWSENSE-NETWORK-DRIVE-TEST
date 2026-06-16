const { Reading } = require('../models');

/**
 * Handles exporting collected signal readings to downloadable CSV or GeoJSON files.
 * POST /export
 */
exports.exportData = async (req, res) => {
  try {
    const { format, session_id } = req.body;

    const queryOptions = {
      order: [['timestamp', 'ASC']]
    };

    if (session_id) {
      queryOptions.where = { session_id };
    }

    const readings = await Reading.findAll(queryOptions);

    if (readings.length === 0) {
      return res.status(404).json({
        success: false,
        error: 'No measurement records found matching the specified parameters for export.'
      });
    }

    const exportFormat = (format || 'csv').toLowerCase();

    if (exportFormat === 'geojson') {
      // 1. Build GeoJSON FeatureCollection
      const geojson = {
        type: 'FeatureCollection',
        features: readings.map(r => ({
          type: 'Feature',
          geometry: {
            type: 'Point',
            coordinates: [r.longitude, r.latitude]
          },
          properties: {
            id: r.id,
            sessionId: r.session_id,
            timestamp: r.timestamp,
            rsrp: r.RSRP,
            rsrq: r.RSRQ,
            sinr: r.SINR,
            networkType: r.network_type,
            operator: r.operator_name,
            gpsAccuracy: r.gps_accuracy
          }
        }))
      };

      res.setHeader('Content-Type', 'application/json');
      res.setHeader('Content-Disposition', `attachment; filename=telemetry_export_${Date.now()}.geojson`);
      return res.status(200).send(JSON.stringify(geojson, null, 2));
    } else {
      // 2. Build plain-text CSV representation
      let csvContent = 'id,session_id,timestamp,latitude,longitude,RSRP,RSRQ,SINR,operator_name,network_type,gps_accuracy\n';
      
      readings.forEach(r => {
        csvContent += `"${r.id}","${r.session_id}",${r.timestamp},${r.latitude},${r.longitude},${r.RSRP},${r.RSRQ},${r.SINR},"${r.operator_name || ''}","${r.network_type || ''}",${r.gps_accuracy}\n`;
      });

      res.setHeader('Content-Type', 'text/csv');
      res.setHeader('Content-Disposition', `attachment; filename=telemetry_export_${Date.now()}.csv`);
      return res.status(200).send(csvContent);
    }
  } catch (error) {
    console.error('Error in exportData:', error);
    return res.status(500).json({
      success: false,
      error: 'Internal server error while exporting database files.',
      details: error.message
    });
  }
};
