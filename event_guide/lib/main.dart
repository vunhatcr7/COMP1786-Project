import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() => runApp(const EventGuide());

String dateLabel(DateTime date) =>
    '${date.day.toString().padLeft(2, '0')}/'
    '${date.month.toString().padLeft(2, '0')}/${date.year}';

class CatalogueEvent {
  const CatalogueEvent(this.id, this.details);

  final String id;
  final Map<String, dynamic> details;

  String field(String name) => details[name]?.toString() ?? '';

  List<Map<String, dynamic>> get sessions {
    final data = details['sessions'];
    final values = data is Map ? data.values : const [];
    return values.whereType<Map<String, dynamic>>().toList()
      ..sort((a, b) => '${a['time']}'.compareTo('${b['time']}'));
  }
}

List<CatalogueEvent> decodeCatalogue(String body) {
  final data = jsonDecode(body);
  if (data == null) return [];
  if (data is! Map<String, dynamic>) {
    throw const FormatException('Expected a Firebase catalogue');
  }
  return [
    for (final entry in data.entries)
      if (entry.value case final Map<String, dynamic> event
          when event['name'] is String && event['date'] is String)
        CatalogueEvent(entry.key, event),
  ];
}

class EventGuide extends StatelessWidget {
  const EventGuide({super.key});

  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'Event Guide',
    theme: ThemeData(colorSchemeSeed: const Color(0xff173c62)),
    home: const CataloguePage(),
  );
}

class CataloguePage extends StatefulWidget {
  const CataloguePage({super.key});

  @override
  State<CataloguePage> createState() => _CataloguePageState();
}

class _CataloguePageState extends State<CataloguePage> {
  final _preferences = SharedPreferencesAsync();
  final _url = TextEditingController();
  final _query = TextEditingController();
  final _host = RegExp(
    r'^[a-z0-9-]+(?:\.firebaseio\.com|\.[a-z0-9-]+\.firebasedatabase\.app)$',
  );
  var _events = <CatalogueEvent>[];
  var _favourites = <String>{};
  var _base = '';
  var _status = 'Enter the Firebase database URL to load events.';
  bool _loading = true;
  bool _saving = false;
  bool _favouritesOnly = false;
  DateTime? _date;

  @override
  void initState() {
    super.initState();
    _restore();
  }

  Future<void> _restore() async {
    try {
      final saved = await _preferences.getString('catalogue-url');
      if (!mounted) return;
      _url.text = saved ?? '';
    } catch (_) {
      if (mounted) _status = 'Saved settings could not be loaded.';
    }
    if (!mounted) return;
    setState(() => _loading = false);
    if (_url.text.isNotEmpty) await _refresh();
  }

  Future<void> _refresh() async {
    final base = _url.text.trim().replaceFirst(RegExp(r'/+$'), '');
    final uri = Uri.tryParse(base);
    if (uri == null ||
        !_host.hasMatch(uri.host) ||
        base != 'https://${uri.host}') {
      setState(
        () => _status = 'Enter the original HTTPS Firebase database URL.',
      );
      return;
    }
    setState(() {
      _loading = true;
      _status = 'Loading cloud events…';
      if (base != _base) {
        _base = base;
        _events = [];
        _favourites = {};
      }
    });
    var storageAvailable = true;
    try {
      final saved = await _preferences.getString('catalogue:$base');
      final favourites = await _preferences.getStringList('favourites:$base');
      await _preferences.setString('catalogue-url', base);
      if (!mounted) return;
      setState(() {
        if (saved != null) _events = decodeCatalogue(saved);
        _favourites = favourites?.toSet() ?? {};
      });
    } catch (_) {
      storageAvailable = false;
    }
    if (!mounted) return;
    final client = HttpClient()
      ..connectionTimeout = const Duration(seconds: 10);
    try {
      final body = await (() async {
        final request = await client.getUrl(
          uri.replace(path: '/comp1786/catalogue.json'),
        );
        request.followRedirects = false;
        final response = await request.close();
        if (response.statusCode != HttpStatus.ok) {
          throw HttpException('HTTP ${response.statusCode}');
        }
        return response.transform(utf8.decoder).join();
      })().timeout(const Duration(seconds: 15));
      final events = decodeCatalogue(body);
      try {
        await _preferences.setString('catalogue:$base', body);
      } catch (_) {
        storageAvailable = false;
      }
      if (!mounted) return;
      setState(() {
        _events = events;
        _status = !storageAvailable
            ? 'Catalogue loaded. Local storage is unavailable.'
            : events.isEmpty
            ? 'The cloud catalogue is empty.'
            : 'Cloud catalogue updated.';
      });
    } on Exception catch (error) {
      if (!mounted) return;
      setState(() {
        final reason = error is HttpException ? ' (${error.message})' : '';
        _status = _events.isEmpty
            ? 'Could not load the catalogue$reason. Check the URL and connection.'
            : 'Refresh failed$reason. Showing the last saved catalogue.';
      });
    } finally {
      client.close(force: true);
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _toggleFavourite(String id) async {
    final updated = {..._favourites};
    if (!updated.remove(id)) updated.add(id);
    setState(() => _saving = true);
    try {
      await _preferences.setStringList('favourites:$_base', updated.toList());
      if (mounted) setState(() => _favourites = updated);
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Could not save the favourite. Try again.'),
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  Future<void> _selectDate() async {
    final date = await showDatePicker(
      context: context,
      firstDate: DateTime(1900),
      lastDate: DateTime(9999, 12, 31),
      initialDate: _date ?? DateTime.now(),
    );
    if (mounted && date != null) setState(() => _date = date);
  }

  @override
  void dispose() {
    _url.dispose();
    _query.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final query = _query.text.trim().toLowerCase();
    final date = _date;
    final matches = _events.where(
      (event) =>
          event.field('name').toLowerCase().contains(query) &&
          (date == null || event.field('date') == dateLabel(date)) &&
          (!_favouritesOnly || _favourites.contains(event.id)),
    );
    return Scaffold(
      appBar: AppBar(title: const Text('Event Guide')),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            ExpansionTile(
              initiallyExpanded: _base.isEmpty,
              title: const Text('Cloud catalogue'),
              expandedCrossAxisAlignment: CrossAxisAlignment.start,
              children: [
                TextField(
                  controller: _url,
                  enabled: !_loading,
                  keyboardType: TextInputType.url,
                  autocorrect: false,
                  decoration: const InputDecoration(
                    labelText: 'Firebase Realtime Database URL',
                    border: OutlineInputBorder(),
                  ),
                ),
                const SizedBox(height: 8),
                FilledButton(
                  onPressed: _loading || _saving ? null : _refresh,
                  child: const Text('Connect and refresh'),
                ),
              ],
            ),
            if (_loading) const LinearProgressIndicator(),
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 12),
              child: Semantics(liveRegion: true, child: Text(_status)),
            ),
            TextField(
              controller: _query,
              onChanged: (_) => setState(() {}),
              decoration: const InputDecoration(
                labelText: 'Search event name',
                prefixIcon: Icon(Icons.search),
                border: OutlineInputBorder(),
              ),
            ),
            const SizedBox(height: 12),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                OutlinedButton.icon(
                  onPressed: _selectDate,
                  icon: const Icon(Icons.calendar_today),
                  label: Text(date == null ? 'Event date' : dateLabel(date)),
                ),
                TextButton(
                  onPressed: () => setState(() {
                    _query.clear();
                    _date = null;
                  }),
                  child: const Text('Clear filters'),
                ),
                FilterChip(
                  label: const Text('Favourites only'),
                  selected: _favouritesOnly,
                  onSelected: (value) =>
                      setState(() => _favouritesOnly = value),
                ),
              ],
            ),
            const SizedBox(height: 12),
            if (!_loading && matches.isEmpty)
              Text(
                _favouritesOnly
                    ? 'No matching favourites.'
                    : 'No matching events.',
              ),
            for (final event in matches) _eventCard(context, event),
          ],
        ),
      ),
    );
  }

  Widget _eventCard(BuildContext context, CatalogueEvent event) {
    final selected = _favourites.contains(event.id);
    final sessions = event.sessions;
    return Card(
      margin: const EdgeInsets.only(bottom: 12),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              event.field('name'),
              style: Theme.of(context).textTheme.titleLarge,
            ),
            Text("${event.field('date')} · ${event.field('location')}"),
            Text("${event.field('type')} · ${event.field('status')}"),
            Text("Organiser: ${event.field('organiser')}"),
            if (event.field('description').isNotEmpty)
              Text(event.field('description')),
            OutlinedButton.icon(
              onPressed: _loading || _saving
                  ? null
                  : () => _toggleFavourite(event.id),
              icon: Icon(selected ? Icons.favorite : Icons.favorite_border),
              label: Text(selected ? 'Remove favourite' : 'Add to favourites'),
            ),
            if (sessions.isNotEmpty)
              ExpansionTile(
                tilePadding: EdgeInsets.zero,
                title: Text('Sessions (${sessions.length})'),
                children: [
                  for (final session in sessions)
                    ListTile(
                      title: Text(
                        "${session['time'] ?? ''} · ${session['name'] ?? ''}",
                      ),
                      subtitle: Text(
                        "${session['type'] ?? ''} · ${session['room'] ?? ''}",
                      ),
                    ),
                ],
              ),
          ],
        ),
      ),
    );
  }
}
