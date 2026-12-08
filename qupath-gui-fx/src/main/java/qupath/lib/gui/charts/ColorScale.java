package qupath.lib.gui.charts;

import java.util.Collection;
import java.util.List;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.chart.XYChart;
import javafx.scene.paint.Color;

/**
 * A simple color scale for mapping continuous or discrete values to colors in scatter charts and more.
 */
public interface ColorScale {

    /**
     * Prepare the color scale min, max and ticks
     * @param series the data to be plotted
     */
    void prepare(List<? extends XYChart.Series<?, ?>> series);

    /**
     * Get the color for a particular point in a particular series
     * @param series the series the point belongs to
     * @param data the data item itself
     * @return the color the point should be displayed in
     */
    Color getColor(XYChart.Series<?, ?> series, XYChart.Data<?, ?> data);

    /**
     * Get the legend item for a collection of series
     * @param series the series
     * @param side the side to display the legend on
     * @return a Node
     */
    Node createLegend(Collection<? extends XYChart.Series<?, ?>> series, Side side);
}
