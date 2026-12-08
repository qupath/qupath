package qupath.lib.gui.charts;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import qupath.lib.gui.tools.ColorToolsFX;
import qupath.lib.objects.PathObject;

/**
 * Color scales for JavaFX charts.
 */
public class ColorScales {

	/**
	 * Color points based on the series they belong to, labeling them using the series name.
	 * This is more-or-less equivalent to the native way that Charts work.
	 */
    public static ColorScale colorBySeriesName() {
		return new AbstractColorScale() {
			private int colorIdx = 0;
			private final Map<String, Color> colorMap = new HashMap<>();

			// my best attempt at non-terrible non-clashing default colors. Could instead use something from ColorBrewer
			/**
			 * A default color palette when colors aren't supplied
			 * @return An immutable list of pre-defined colors.
			 */
			List<Color> getDefaultColors() {
				return List.of(
						Color.FIREBRICK, Color.DODGERBLUE, Color.FORESTGREEN,
						Color.GOLDENROD, Color.DARKMAGENTA, Color.TEAL,
						Color.DEEPPINK, Color.CHOCOLATE, Color.SLATEBLUE,
						Color.DARKSLATEGRAY);
			}

			private Color getNextColor() {
				int i = colorIdx++;
				var palette = getDefaultColors();
				if (i < palette.size()) {
					return palette.get(i);
				}
				int n = i - palette.size();
				double hue = (n * 137.5) % 360;
				return Color.hsb(hue, 0.6, 0.7);
			}


			@Override
			public Color getColor(XYChart.Series<?, ?> series, XYChart.Data<?, ?> data) {
				return colorMap.computeIfAbsent(series.getName(), _ -> getNextColor());
			}

		};
	}

	/**
	 * Create a continuous color scale based on {@link PathObject} and {@link qupath.lib.measurements.MeasurementList}.
	 * @param measurement the measurement name
	 * @return a continuous color scale
	 */
	public ContinuousColorScale fromMeasurement(String measurement) {
		return new MeasurementColorScale(measurement);
	}


	/**
	 * A continuous color scale based on QuPath measurements.
	 */
	static class MeasurementColorScale extends ContinuousColorScale {

		private MeasurementColorScale(String name) {
			super(name);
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

		private double getMeasurement(XYChart.Data<?, ?> data) {
			if (data.getExtraValue() instanceof PathObject pathObject) {
				return pathObject.getMeasurementList().get(name);
			} else {
				return Double.NaN;
			}
		}

		@Override
		public Color getColor(XYChart.Series<?, ?> series, XYChart.Data<?, ?> data) {
			double val = getMeasurement(data);
			if (!Double.isFinite(val)) {
				return Color.TRANSPARENT;
			}
			return ColorToolsFX.getCachedColor(
					colorMap.getColor(val, colorAxis.getLowerBound(), colorAxis.getUpperBound())
			);
		}
	}


	/**
	 * An abstract class that provides a shared legend item for each category in the data,
	 * whether that is provided by series name or otherwise.
	 */
	static abstract class AbstractColorScale implements ColorScale {

		@Override
		public void prepare(List<? extends XYChart.Series<?, ?>> seriesList) {}

		@Override
		public Node createLegend(Collection<? extends XYChart.Series<?, ?>> seriesCollection, Side side) {
			double spacing = 5;
			Pane pane = side.isVertical() ? createVBox(spacing) : createHBox(spacing);

			Set<String> categories = new HashSet<>();
			for (var series : seriesCollection) {
				for (var item : series.getData()) {
					var category = getCategory(series, item);
					if (categories.add(category)) {
						Label label = new Label(category);
						var color = getColor(series, item);
						Node symbol = new Circle(5, color);
						symbol.getStyleClass().setAll("chart-legend-item-symbol");
						label.setGraphic(symbol);
						pane.getChildren().add(label);
					}
				}
			}
			return pane;
		}


		private HBox createHBox(double spacing) {
			var box = new HBox();
			box.setMaxWidth(Double.MAX_VALUE);
			box.setSpacing(spacing);
			box.setAlignment(Pos.CENTER);
			return box;
		}

		private VBox createVBox(double spacing) {
			var box = new VBox();
			box.setMaxHeight(Double.MAX_VALUE);
			box.setSpacing(spacing);
			box.setAlignment(Pos.CENTER_LEFT);
			return box;
		}

		protected String getCategory(XYChart.Series<?, ?> series, XYChart.Data<?, ?> data) {
			return series.getName();
		}
	}
}
