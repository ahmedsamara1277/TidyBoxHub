import 'package:flutter_test/flutter_test.dart';
import 'package:tidyboxhub_mobile/main.dart';

void main() {
  testWidgets('TidyBoxHubApp boots', (WidgetTester tester) async {
    await tester.pumpWidget(const TidyBoxHubApp());
    expect(find.text('TidyBoxHub Full Parity'), findsOneWidget);
  });
}
