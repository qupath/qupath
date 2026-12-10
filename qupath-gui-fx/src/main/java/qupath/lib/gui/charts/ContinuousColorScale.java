package qupath.lib.gui.charts;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import qupath.lib.color.ColorMaps;
import qupath.lib.gui.tools.ColorToolsFX;

/**
 * Color points based on a continuous measurement.
 */
public abstract class ContinuousColorScale implements ColorScale {

    protected final NumberAxis colorAxis = new NumberAxis();
    protected String name;
    protected ColorMaps.ColorMap colorMap = ColorMaps.getDefaultColorMap();
    private double upperBound = Double.NEGATIVE_INFINITY;
    private double lowerBound = Double.POSITIVE_INFINITY;

    ContinuousColorScale(String name) {
        this.name = name;
        colorAxis.setLabel(this.name);
        colorAxis.setForceZeroInRange(false);
        colorAxis.setMinorTickVisible(false);
        colorAxis.setAnimated(false);
    }

    /**
     * Set the scale name
     *
     * @param name the name
     * @return this scale
     */
    public ContinuousColorScale name(String name) {
        this.name = name;
        return this;
    }

    /**
     * Set the color map
     *
     * @param colorMap the color map
     * @return this scale
     */
    public ContinuousColorScale colorMap(ColorMaps.ColorMap colorMap) {
        this.colorMap = colorMap;
        return this;
    }

    /**
     * Set whether the legend auto-ranges based on the input data or is manually set
     *
     * @param autoRanging whether to use autoranging see {@link NumberAxis}
     * @return this scale
     */
    public ContinuousColorScale autoRanging(boolean autoRanging) {
        colorAxis.setAutoRanging(autoRanging);
        return this;
    }

    /**
     * The scale's lower bound (useful if not autoranging)
     *
     * @param lowerBound the lower bound
     * @return this scale
     */
    public ContinuousColorScale lowerBound(double lowerBound) {
        this.lowerBound = lowerBound;
        return this;
    }

    /**
     * The scale's upper bound (useful if not autoranging)
     *
     * @param upperBound the upper bound
     * @return this scale
     */
    public ContinuousColorScale upperBound(double upperBound) {
        this.upperBound = upperBound;
        return this;
    }

    /**
     * Set the tick unit
     *
     * @param tickUnit the increment between ticks in data units
     * @return this scale
     */
    public ContinuousColorScale tickUnit(double tickUnit) {
        this.colorAxis.setTickUnit(tickUnit);
        return this;
    }

    /**
     * Set the tick unit based on the upper and lower bounds of the scale and an integer number of ticks
     *
     * @param numTicks the number of ticks
     * @return this scale
     * @throws UnsupportedOperationException if the scale bounds are not yet set
     */
    public ContinuousColorScale numTicks(int numTicks) {
        if (!Double.isFinite(upperBound) || !Double.isFinite(lowerBound)) {
            throw new UnsupportedOperationException("Cannot set number ticks when bounds are unknown.");
        }
        return tickUnit(Math.abs(upperBound - lowerBound) / (numTicks - 1));
    }

    /**
     * Get the current lower bound of the scale
     *
     * @return the lower bound
     */
    public double getLowerBound() {
        return this.lowerBound;
    }

    /**
     * Get the current upper bound of the scale
     *
     * @return the current upper bound
     */
    public double getUpperBound() {
        return this.upperBound;
    }

    /**
     * Get whether the scale uses autoranging (see {@link NumberAxis})
     *
     * @return whether the scale uses autoranging
     */
    public boolean isAutoRanging() {
        return colorAxis.isAutoRanging();
    }

    /**
     * Get the current tick unit
     *
     * @return the current tick unit
     */
    public double getTickUnit() {
        return this.colorAxis.getTickUnit();
    }


    @Override
    public void prepare(List<? extends XYChart.Series<?, ?>> seriesList) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (var series : seriesList) {
            for (var data : series.getData()) {
                double val = getMeasurement(data);
                if (!Double.isFinite(val)) {
                    continue;
                }
                min = Math.min(min, val);
                max = Math.max(max, val);
            }
        }
        if (min == Double.POSITIVE_INFINITY && max == Double.NEGATIVE_INFINITY) {
            return;
        }
        if (isAutoRanging()) {
            lowerBound(Math.min(min, getLowerBound()));
            upperBound(Math.max(max, getUpperBound()));
        } else {
            if (getLowerBound() == Double.POSITIVE_INFINITY) {
                lowerBound(Math.min(min, getLowerBound()));
            }
            if (getUpperBound() == Double.NEGATIVE_INFINITY) {
                upperBound(Math.max(max, getUpperBound()));
            }
        }
        // first set the bounds directly so that we can calculate colors
        colorAxis.setLowerBound(getLowerBound());
        colorAxis.setUpperBound(getUpperBound());
        // then call invalidateRange so we hopefully get the nice auto-ranging from jfx (if set)
        colorAxis.invalidateRange(List.of());
    }

    protected abstract double getMeasurement(XYChart.Data<?, ?> data);

    @Override
    public Node createLegend(Collection<? extends XYChart.Series<?, ?>> series, Side side) {
        Region scaleRect = new Region();
        List<Stop> stops = createStops(colorMap, colorAxis.getLowerBound(), colorAxis.getUpperBound());
        LinearGradient grad;
        if (side.isVertical()) {
            grad = new LinearGradient(0, 1, 0, 0, true, CycleMethod.NO_CYCLE, stops);
        } else {
            grad = new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, stops);
        }
        scaleRect.setBackground(new Background(new BackgroundFill(grad, null, null)));

        // in case one scale is displayed in multiple places
        var displayAxis = copyColorAxis();
//        var displayAxis = colorAxis;

        Pane container;
        if (side.isVertical()) {
            var box = new HBox();
            if (side == Side.LEFT) {
                box.getChildren().addAll(displayAxis, scaleRect);
            } else {
                box.getChildren().addAll(scaleRect, displayAxis);
            }
            scaleRect.setPrefWidth(20); // consider parameterizing
            displayAxis.setSide(side);
            container = box;
            container.setPadding(new Insets(25, 5, 25, 5));
        } else {
            var box = new VBox();
            if (side == Side.TOP) {
                box.getChildren().addAll(displayAxis, scaleRect);
            } else {
                box.getChildren().addAll(scaleRect, displayAxis);
            }
            scaleRect.setPrefHeight(20); // consider parameterizing
            displayAxis.setSide(side);
            container = box;
            container.setPadding(new Insets(5, 25, 5, 25));
        }
        container.getStyleClass().add("chart-legend");
        return container;
    }

    private NumberAxis copyColorAxis() {
        var copyAxis = new NumberAxis();
        copyAxis.setLabel(this.name);
        copyAxis.setMinorTickVisible(false);
        copyAxis.setForceZeroInRange(false);
        copyAxis.setAnimated(false);
        copyAxis.setLowerBound(getLowerBound());
        copyAxis.setUpperBound(getUpperBound());
        copyAxis.setTickUnit(colorAxis.getTickUnit());
        copyAxis.setAutoRanging(isAutoRanging());
        copyAxis.invalidateRange(List.of());
        return copyAxis;
    }

    static List<Stop> createStops(ColorMaps.ColorMap colorMap, double min, double max) {
        int nStep = 100;
        double range = Math.abs(max - min);
        double step = 1.0 / (nStep - 1);
        List<Stop> stops = new ArrayList<>();
        for (double current = 0; current <= 1; current += step) {
            double cVal = min + (range * current);
            var color = ColorToolsFX.getCachedColor(colorMap.getColor(cVal, min, max));
            stops.add(new Stop(current, color));
        }
        return stops;
    }
}
