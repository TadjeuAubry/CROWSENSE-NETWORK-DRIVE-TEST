const express = require('express');
const router = express.Router();

// Controllers import
const sessionController = require('../controllers/sessionController');
const readingController = require('../controllers/readingController');
const coverageController = require('../controllers/coverageController');
const exportController = require('../controllers/exportController');

// Security middleware import for anonymous bearer validation
const authGuard = require('../middleware/auth');

/**
 * -------------------------------------------------------------
 * Sessions Telemetry Routes
 * -------------------------------------------------------------
 */
router.post('/sessions', authGuard, sessionController.createSession);
router.get('/sessions', sessionController.getAllSessions); // Admin/viewer accessible

/**
 * -------------------------------------------------------------
 * Readings Telemetry Routes
 * -------------------------------------------------------------
 */
router.post('/readings', authGuard, readingController.uploadReadings);
router.get('/readings/:sessionId', readingController.getReadingsBySession);

/**
 * -------------------------------------------------------------
 * Spatial Coverage Prediction overlays
 * -------------------------------------------------------------
 */
router.get('/coverage', coverageController.getCoverage);

/**
 * -------------------------------------------------------------
 * Data File Exporter
 * -------------------------------------------------------------
 */
router.post('/export', exportController.exportData);

module.exports = router;
